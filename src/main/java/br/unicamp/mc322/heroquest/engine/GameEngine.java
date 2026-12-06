package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.board.StepOutcome;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Dwarf;
import br.unicamp.mc322.heroquest.entity.hero.Elf;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.hero.Wizard;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.ConsumableItem;
import br.unicamp.mc322.heroquest.item.Item;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Interactive CLI game controller decoupling all terminal I/O from domain entities via a single
 * injected {@link BufferedReader}, {@link PrintWriter}, {@link DiceRoller}, and {@link ConsoleRenderer}.
 */
public final class GameEngine {

    private final BufferedReader input;
    private final PrintWriter output;
    private final DiceRoller dice;
    private final ConsoleRenderer renderer;
    private final ArmoryShop armory = new ArmoryShop();

    public GameEngine(
            BufferedReader input,
            PrintWriter output,
            DiceRoller dice,
            ConsoleRenderer renderer) {
        this.input = input;
        this.output = output;
        this.dice = dice;
        this.renderer = renderer;
    }

    public void runInteractiveSession() {
        println(renderer.renderTitleBanner());
        println("");
        println("Choose Game Mode:");
        println("  [1] 3-Quest HeroQuest Campaign (with King's Armory between quests)");
        println("  [2] Classic Single Dungeon (original MC322 22-room HeroQuest board)");
        println("  [3] Procedural Single Dungeon (freshly generated monsters, chests & traps)");
        println("  [Q] Quit");

        String modeChoice = promptLine("Select mode [1-3, default 1]: ");
        if (modeChoice == null || modeChoice.equalsIgnoreCase("Q")) {
            println("Farewell, adventurer!");
            return;
        }
        int mode = parseMenuInt(modeChoice, 1, 1, 3);

        Hero hero = promptCreateHero();
        if (hero == null) {
            println("Farewell, adventurer!");
            return;
        }

        if (mode == 1) {
            runCampaign(hero);
        } else if (mode == 2) {
            DungeonBoard classic = CampaignFactory.createClassicDungeon(hero);
            playQuest(classic);
        } else {
            DungeonBoard procedural = CampaignFactory.createProceduralDungeon(hero, dice);
            playQuest(procedural);
        }
    }

    private void runCampaign(Hero hero) {
        DungeonBoard q1 = CampaignFactory.createQuest1TheTrial(hero);
        if (playQuest(q1) != QuestResult.VICTORY) {
            return;
        }
        hero.prepareForNextQuest();
        if (!visitArmory(hero, "Between Quest 1 and Quest 2")) {
            return;
        }

        DungeonBoard q2 = CampaignFactory.createQuest2ForgottenCrypts(hero, dice);
        if (playQuest(q2) != QuestResult.VICTORY) {
            return;
        }
        hero.prepareForNextQuest();
        if (!visitArmory(hero, "Final Preparations Before Zargon's Sanctum")) {
            return;
        }

        DungeonBoard q3 = CampaignFactory.createQuest3ZargonsSanctum(hero);
        if (playQuest(q3) == QuestResult.VICTORY) {
            println("");
            println(
                    renderer.renderVictoryBanner(
                            hero, "CAMPAIGN COMPLETE -- ZARGON'S SANCTUM VANQUISHED!"));
        }
    }

    public QuestResult playQuest(DungeonBoard board) {
        Hero hero = board.getHero();
        List<String> logs = new ArrayList<>();
        logs.add(board.getQuestBriefing());
        int turn = 1;

        while (hero.isAlive()) {
            hero.clearTurnDefenseBuff();
            boolean movementDone = false;
            boolean actionDone = false;

            if (hero.consumeStunTurn()) {
                logs.add(hero.getName() + " is STUNNED and skips this turn!");
                runMonsterPhase(board, logs);
                turn++;
                continue;
            }

            boolean endHeroTurn = false;
            while (!endHeroTurn && hero.isAlive()) {
                if (board.getObjective() == QuestObjective.CLEAR_ALL_MONSTERS
                        && board.getAliveMonsters().isEmpty()) {
                    println(renderer.renderFrame(board, turn, movementDone, actionDone, logs));
                    println(renderer.renderVictoryBanner(board.getHero(), board.getQuestTitle()));
                    return QuestResult.VICTORY;
                }

                println(renderer.renderFrame(board, turn, movementDone, actionDone, logs));
                printActionMenu(hero, movementDone, actionDone);

                String raw = promptLine("Command: ");
                if (raw == null) {
                    return QuestResult.QUIT;
                }
                String cmd = raw.trim().toUpperCase(Locale.ROOT);
                if (cmd.isEmpty()) {
                    continue;
                }

                try {
                    switch (cmd) {
                        case "1", "M" -> {
                            if (movementDone) {
                                throw new InvalidActionException(
                                        "You already moved this turn. Take an Action or [E] End Turn.");
                            }
                            runMovementPhase(board, turn, actionDone, logs);
                            movementDone = true;
                        }
                        case "2", "A" -> {
                            if (actionDone) {
                                throw new InvalidActionException(
                                        "You already used your Action this turn.");
                            }
                            runAttackAction(board, logs);
                            actionDone = true;
                        }
                        case "3", "C" -> {
                            if (actionDone) {
                                throw new InvalidActionException(
                                        "You already used your Action this turn.");
                            }
                            runCastSpellAction(board, logs);
                            actionDone = true;
                        }
                        case "4", "S" -> {
                            if (actionDone) {
                                throw new InvalidActionException(
                                        "You already used your Action this turn.");
                            }
                            logs.addAll(board.searchNearby(hero));
                            actionDone = true;
                        }
                        case "5", "D" -> {
                            if (actionDone) {
                                throw new InvalidActionException(
                                        "You already used your Action this turn.");
                            }
                            runDisarmTrapAction(board, logs);
                            actionDone = true;
                        }
                        case "6", "I" -> runInventoryMenu(board, logs);
                        case "7", "U" -> {
                            if (actionDone) {
                                throw new InvalidActionException(
                                        "You already used your Action this turn.");
                            }
                            logs.addAll(hero.useClassAbility(board, dice));
                            actionDone = true;
                        }
                        case "8", "F" -> {
                            if (runInteractProp(board, logs)) {
                                println(
                                        renderer.renderFrame(
                                                board, turn, movementDone, actionDone, logs));
                                println(
                                        renderer.renderVictoryBanner(
                                                hero, board.getQuestTitle()));
                                return QuestResult.VICTORY;
                            }
                        }
                        case "9", "E" -> endHeroTurn = true;
                        case "H", "?" -> println(renderer.renderHelpAndLegend());
                        case "Q" -> {
                            println("Exiting dungeon. Until next quest!");
                            return QuestResult.QUIT;
                        }
                        default -> logs.add("Unknown command '" + raw + "'. Type [H] for help.");
                    }
                } catch (GameRuleException ex) {
                    logs.add("Rule: " + ex.getMessage());
                }

                if (board.getObjective() == QuestObjective.CLEAR_ALL_MONSTERS
                        && board.getAliveMonsters().isEmpty()) {
                    println(renderer.renderFrame(board, turn, movementDone, actionDone, logs));
                    println(renderer.renderVictoryBanner(hero, board.getQuestTitle()));
                    return QuestResult.VICTORY;
                }
            }

            if (!hero.isAlive()) {
                break;
            }
            runMonsterPhase(board, logs);
            turn++;
        }

        println(renderer.renderFrame(board, turn, true, true, logs));
        println(renderer.renderDefeatBanner(hero));
        return QuestResult.DEFEAT;
    }

    private void runMovementPhase(
            DungeonBoard board, int turn, boolean actionDone, List<String> logs) {
        Hero hero = board.getHero();
        List<Integer> rolls = dice.rollMovementDice(2);
        int bonus = hero.getMovementBonus();
        int remaining = rolls.stream().mapToInt(Integer::intValue).sum() + bonus;
        String bonusText = bonus > 0 ? " +" + bonus + " (Elven Grace)" : "";
        logs.add(
                hero.getName()
                        + " rolled movement 2d6="
                        + rolls
                        + bonusText
                        + " -> "
                        + remaining
                        + " step(s).");

        while (remaining > 0 && hero.isAlive()) {
            println(renderer.renderFrame(board, turn, false, actionDone, logs));
            String moveInput =
                    promptLine(
                            "Move ["
                                    + remaining
                                    + " left] (W/A/S/D, chains like 'ddss', or P to stop): ");
            if (moveInput == null) {
                return;
            }
            String trimmed = moveInput.trim().toUpperCase(Locale.ROOT);
            if (trimmed.isEmpty() || trimmed.equals("P") || trimmed.equals("0")) {
                logs.add(hero.getName() + " stopped moving with " + remaining + " step(s) unused.");
                return;
            }

            for (int i = 0; i < trimmed.length() && remaining > 0 && hero.isAlive(); i++) {
                String ch = String.valueOf(trimmed.charAt(i));
                if (ch.equals("P")) {
                    return;
                }
                Optional<Direction> dir = Direction.fromInput(ch);
                if (dir.isEmpty()) {
                    logs.add("Invalid direction key '" + ch + "'. Use W/A/S/D or P.");
                    break;
                }
                try {
                    StepOutcome step = board.moveHeroStep(dir.get(), dice);
                    logs.addAll(step.events());
                    remaining--;
                    if (step.haltedMovement()) {
                        return;
                    }
                } catch (GameRuleException ex) {
                    logs.add(ex.getMessage());
                    break;
                }
            }
        }
    }

    private void runAttackAction(DungeonBoard board, List<String> logs) throws GameRuleException {
        Hero hero = board.getHero();
        List<Monster> targets =
                board.getAliveMonsters().stream()
                        .filter(
                                m ->
                                        hero.canAttackAtDistance(
                                                hero.getPosition().manhattanDistanceTo(m.getPosition())))
                        .filter(m -> board.hasLineOfSight(hero.getPosition(), m.getPosition()))
                        .toList();

        if (targets.isEmpty()) {
            throw new OutOfRangeException(
                    "No enemies within weapon range ("
                            + hero.getMinAttackRange()
                            + ".."
                            + hero.getMaxAttackRange()
                            + ") and line of sight.");
        }

        Monster target;
        if (targets.size() == 1) {
            target = targets.get(0);
        } else {
            println("Select target to attack:");
            for (int i = 0; i < targets.size(); i++) {
                Monster m = targets.get(i);
                int dist = hero.getPosition().manhattanDistanceTo(m.getPosition());
                println(
                        String.format(
                                "  [%d] %s (%d/%d HP) @ %s (dist %d)",
                                i + 1,
                                m.getName(),
                                m.getCurrentHp(),
                                m.getMaxHp(),
                                m.getPosition().formatCoord(),
                                dist));
            }
            String choice = promptLine("Target [1-" + targets.size() + ", 0 cancel]: ");
            int idx = parseMenuInt(choice, 1, 0, targets.size());
            if (idx == 0) {
                throw new InvalidActionException("Attack cancelled.");
            }
            target = targets.get(idx - 1);
        }

        CombatResult result = hero.attackTarget(target, board, dice);
        logs.addAll(result.formatLogLines());
    }

    private void runCastSpellAction(DungeonBoard board, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        List<Spell> spells = hero.getActiveSpells();
        if (spells.isEmpty()) {
            throw new InvalidActionException(
                    hero.getName() + " has no prepared spells remaining.");
        }
        println("Prepared Spellbook:");
        for (int i = 0; i < spells.size(); i++) {
            Spell s = spells.get(i);
            println(String.format("  [%d] %-15s -- %s", i + 1, s.getName(), s.getDescription()));
        }
        String raw = promptLine("Choose spell [1-" + spells.size() + ", 0 cancel]: ");
        int idx = parseMenuInt(raw, 0, 0, spells.size());
        if (idx == 0) {
            throw new InvalidActionException("Spell casting cancelled.");
        }
        Spell chosen = spells.get(idx - 1);
        Position targetPos = null;

        if (chosen.requiresEnemyTarget()) {
            List<Monster> targets =
                    board.getAliveMonsters().stream()
                            .filter(
                                    m ->
                                            hero.getPosition().manhattanDistanceTo(m.getPosition())
                                                    <= chosen.getMaxRange())
                            .filter(m -> board.hasLineOfSight(hero.getPosition(), m.getPosition()))
                            .toList();
            if (targets.isEmpty()) {
                throw new OutOfRangeException(
                        "No enemy in LOS within range " + chosen.getMaxRange() + " for " + chosen.getName() + ".");
            }
            if (targets.size() == 1) {
                targetPos = targets.get(0).getPosition();
            } else {
                println("Choose spell target:");
                for (int i = 0; i < targets.size(); i++) {
                    Monster m = targets.get(i);
                    println(
                            String.format(
                                    "  [%d] %s (%d/%d HP) @ %s",
                                    i + 1,
                                    m.getName(),
                                    m.getCurrentHp(),
                                    m.getMaxHp(),
                                    m.getPosition().formatCoord()));
                }
                int tIdx = parseMenuInt(promptLine("Target [1-" + targets.size() + "]: "), 1, 1, targets.size());
                targetPos = targets.get(tIdx - 1).getPosition();
            }
        } else if (chosen.requiresTileTarget()) {
            String coords = promptLine("Enter destination 'row col' (within 6 explored tiles): ");
            targetPos = parsePosition(coords);
        }

        SpellEffectResult result = hero.castSpell(idx - 1, targetPos, board, dice);
        logs.addAll(result.logLines());
    }

    private void runDisarmTrapAction(DungeonBoard board, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        Position hPos = hero.getPosition();
        List<Trap> traps = new ArrayList<>();
        board.getPropAt(hPos)
                .filter(Trap.class::isInstance)
                .map(Trap.class::cast)
                .filter(t -> t.isRevealed() && t.isActive())
                .ifPresent(traps::add);
        for (Direction dir : Direction.values()) {
            if (!board.getEdge(hPos, dir).blocksMovement(false)) {
                Position adj = hPos.translate(dir);
                board.getPropAt(adj)
                        .filter(Trap.class::isInstance)
                        .map(Trap.class::cast)
                        .filter(t -> t.isRevealed() && t.isActive())
                        .ifPresent(traps::add);
            }
        }
        if (traps.isEmpty()) {
            throw new InvalidActionException(
                    "No revealed active trap adjacent to " + hero.getName() + ". Use [S] Search first!");
        }
        logs.add(traps.get(0).attemptDisarm(hero, dice));
    }

    private void runInventoryMenu(DungeonBoard board, List<String> logs) throws GameRuleException {
        Hero hero = board.getHero();
        List<Item> items = hero.getInventory().getItems();
        if (items.isEmpty()) {
            throw new InvalidActionException("Your backpack is empty.");
        }
        println("Backpack (" + items.size() + "/12) -- Equip gear or drink potions (free action):");
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            String equippedTag = "";
            if (hero.getMainHand().map(w -> w == item).orElse(false)) {
                equippedTag = " [MAIN HAND]";
            } else if (hero.getOffHand().map(w -> w == item).orElse(false)) {
                equippedTag = " [OFF HAND]";
            } else if (hero.getEquippedArmor().map(a -> a == item).orElse(false)) {
                equippedTag = " [EQUIPPED]";
            }
            println(
                    String.format(
                            "  [%d] %-16s%s -- %s",
                            i + 1, item.getName(), equippedTag, item.getDescription()));
        }
        String raw = promptLine("Use/Equip item [1-" + items.size() + ", 0 cancel]: ");
        int idx = parseMenuInt(raw, 0, 0, items.size());
        if (idx == 0) {
            return;
        }
        Item selected = items.get(idx - 1);
        if (selected instanceof Weapon weapon) {
            hero.equipWeapon(weapon);
            logs.add(hero.getName() + " equipped [" + weapon.getName() + "].");
        } else if (selected instanceof Armor armor) {
            hero.equipArmor(armor);
            logs.add(hero.getName() + " put on [" + armor.getName() + "].");
        } else if (selected instanceof ConsumableItem consumable) {
            logs.add(hero.useConsumable(consumable, board, dice));
        }
    }

    /**
     * Interacts with a Chest, Shrine, or Exit Stairs on or orthogonally adjacent to the Hero.
     * Returns {@code true} if the Hero successfully escaped through the unlocked Exit Stairs.
     */
    private boolean runInteractProp(DungeonBoard board, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        List<PropEntity> candidates = new ArrayList<>();
        board.getPropAt(hero.getPosition()).ifPresent(candidates::add);
        for (Direction dir : Direction.values()) {
            if (!board.getEdge(hero.getPosition(), dir).blocksMovement(false)) {
                board.getPropAt(hero.getPosition().translate(dir)).ifPresent(candidates::add);
            }
        }

        for (PropEntity prop : candidates) {
            if (prop instanceof StairsExit) {
                if (!board.isExitUnlocked()) {
                    throw new InvalidActionException(
                            "Exit Stairs [>>] remain sealed! " + board.describeObjectiveProgress());
                }
                logs.add(hero.getName() + " ascends the Exit Stairs in triumph!");
                return true;
            }
            if (prop instanceof TreasureChest chest && !chest.isOpened()) {
                logs.add(chest.open(hero, dice));
                return false;
            }
            if (prop instanceof AncientShrine shrine && !shrine.isUsed()) {
                logs.add(shrine.bless(hero));
                return false;
            }
        }
        throw new InvalidActionException(
                "No unopened Chest [$$], active Shrine [++], or Exit Stairs [>>] here or adjacent.");
    }

    private void runMonsterPhase(DungeonBoard board, List<String> logs) {
        Hero hero = board.getHero();
        List<Monster> snapshot = new ArrayList<>(board.getAliveMonsters());
        for (Monster monster : snapshot) {
            if (!hero.isAlive()) {
                break;
            }
            logs.addAll(monster.takeTurn(board, hero, dice));
        }
        board.updateVisibility();
    }

    private boolean visitArmory(Hero hero, String heading) {
        println("");
        println(renderer.getPalette().boldYellow("=".repeat(79)));
        println(renderer.getPalette().boldYellow("  THE KING'S ARMORY -- " + heading));
        println(
                "  HP & Spellbook fully restored! Gold available: "
                        + renderer.getPalette().boldYellow(hero.getGold() + "g"));
        println(renderer.getPalette().boldYellow("=".repeat(79)));

        while (true) {
            List<ArmoryShop.CatalogEntry> catalog = armory.getCatalog();
            for (int i = 0; i < catalog.size(); i++) {
                ArmoryShop.CatalogEntry e = catalog.get(i);
                println(
                        String.format(
                                "  [%2d] %-16s (%3dg) -- %s",
                                i + 1, e.label(), e.price(), e.summary()));
            }
            println(
                    "  [R]  Repair Equipped Armor ("
                            + ArmoryShop.ARMOR_REPAIR_COST
                            + "g) | [C] Continue to Next Quest | [Q] Quit");

            String raw = promptLine("Armory [" + hero.getGold() + "g]: ");
            if (raw == null || raw.trim().equalsIgnoreCase("Q")) {
                return false;
            }
            String cmd = raw.trim().toUpperCase(Locale.ROOT);
            if (cmd.equals("C") || cmd.equals("0") || cmd.isEmpty()) {
                return true;
            }
            try {
                if (cmd.equals("R")) {
                    println("  -> " + armory.repairEquippedArmor(hero));
                } else {
                    int idx = parseMenuInt(cmd, -1, 1, catalog.size());
                    if (idx == -1) {
                        println("  Unknown Armory option.");
                    } else {
                        println("  -> " + armory.purchaseItem(hero, idx - 1));
                    }
                }
            } catch (GameRuleException ex) {
                println("  ! " + ex.getMessage());
            }
        }
    }

    private Hero promptCreateHero() {
        println("");
        println("Choose Your Hero Class:");
        HeroArchetype[] archetypes = HeroArchetype.values();
        for (int i = 0; i < archetypes.length; i++) {
            println(
                    String.format(
                            "  [%d] %-10s -- %s",
                            i + 1, archetypes[i].displayName(), archetypes[i].summary()));
        }
        String classLine = promptLine("Select class [1-4, default 1]: ");
        if (classLine == null || classLine.equalsIgnoreCase("Q")) {
            return null;
        }
        int choice = parseMenuInt(classLine, 1, 1, 4);
        String nameLine = promptLine("Enter Hero Name [default 'Aldric']: ");
        if (nameLine == null) {
            return null;
        }
        String name = nameLine.trim().isEmpty() ? "Aldric" : nameLine.trim();
        return createHeroByArchetype(archetypes[choice - 1], name);
    }

    public static Hero createHeroByArchetype(HeroArchetype archetype, String name) {
        return switch (archetype) {
            case BARBARIAN -> new Barbarian(name);
            case DWARF -> new Dwarf(name);
            case ELF -> new Elf(name);
            case WIZARD -> new Wizard(name);
        };
    }

    private void printActionMenu(Hero hero, boolean movementDone, boolean actionDone) {
        println(
                " Actions: "
                        + (movementDone ? "[m]Moved" : "[M]Move")
                        + "  "
                        + (actionDone ? "[a]Acted" : "[A]Attack")
                        + "  [C]Cast  [S]Search  [D]Disarm  [U]"
                        + hero.getClassAbilityName());
        println(" Free:    [I]Inventory/Gear  [F]Interact(Chest/Shrine/Stairs)  [E]End Turn  [H]Help  [Q]Quit");
    }

    private Position parsePosition(String raw) throws InvalidActionException {
        if (raw == null || raw.isBlank()) {
            throw new InvalidActionException("Expected coordinates 'row col' (e.g. '2 4').");
        }
        String[] parts = raw.trim().split("[,\\s]+");
        if (parts.length != 2) {
            throw new InvalidActionException("Expected two integers 'row col' (e.g. '2 4').");
        }
        try {
            return new Position(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (NumberFormatException e) {
            throw new InvalidActionException("Coordinates must be integers: 'row col'.");
        }
    }

    private int parseMenuInt(String raw, int fallback, int min, int max) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return (val >= min && val <= max) ? val : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String promptLine(String prompt) {
        output.print(prompt);
        output.flush();
        try {
            return input.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private void println(String text) {
        output.println(text);
        output.flush();
    }
}
