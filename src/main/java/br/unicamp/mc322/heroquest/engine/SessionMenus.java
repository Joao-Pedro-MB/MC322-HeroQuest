package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Item;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.Teleport;
import br.unicamp.mc322.heroquest.ui.AnimationDirector;
import br.unicamp.mc322.heroquest.ui.BoardOverlay;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import br.unicamp.mc322.heroquest.ui.HudState;
import br.unicamp.mc322.heroquest.ui.OverlayToken;
import br.unicamp.mc322.heroquest.ui.TerminalIO;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Cohesive UI menu controller extracted from {@link GameEngine} handling hero setup,
 * mode selection, in-place TTY modals (inventory with 1..9/A..C slots, spellbook, target picker,
 * help), live interactive Teleport cursor, and the King's Armory between quests.
 */
final class SessionMenus {

    private final TerminalIO io;
    private final ConsoleRenderer renderer;
    private final AnimationDirector animations;
    private final ArmoryShop armory = new ArmoryShop();

    SessionMenus(TerminalIO io, ConsoleRenderer renderer, AnimationDirector animations) {
        this.io = io;
        this.renderer = renderer;
        this.animations = animations;
    }

    Optional<Integer> promptGameMode() {
        String screen =
                String.join(
                        "\n",
                        renderer.renderTitleBanner(),
                        "",
                        " Choose Game Mode:",
                        "   [1] 3-Quest HeroQuest Campaign (with King's Armory between quests)",
                        "   [2] Classic Single Dungeon (original MC322 22-room HeroQuest board)",
                        "   [3] Procedural Single Dungeon (freshly generated monsters, chests & traps)",
                        "   [Q] Quit",
                        "");
        io.renderScreen(screen);
        String choice = io.readCommand(" Select mode [1-3, default 1]: ");
        if (choice == null || choice.equalsIgnoreCase("Q") || choice.equals("CANCEL")) {
            return Optional.empty();
        }
        if (choice.equals("ENTER")) {
            return Optional.of(1);
        }
        return Optional.of(parseMenuInt(choice, 1, 1, 3));
    }

    Optional<Hero> promptCreateHero() {
        HeroArchetype[] archetypes = HeroArchetype.values();
        StringBuilder sb = new StringBuilder();
        sb.append(renderer.renderTitleBanner()).append("\n\n");
        sb.append(" Choose Your Hero Class:\n");
        for (int i = 0; i < archetypes.length; i++) {
            sb.append(
                    String.format(
                            "   [%d] %-10s -- %s%n",
                            i + 1, archetypes[i].displayName(), archetypes[i].summary()));
        }
        sb.append("   [Q] Quit\n");
        io.renderScreen(sb.toString());

        String classKey = io.readCommand(" Select class [1-4, default 1]: ");
        if (classKey == null || classKey.equalsIgnoreCase("Q") || classKey.equals("CANCEL")) {
            return Optional.empty();
        }
        int idx = classKey.equals("ENTER") ? 1 : parseMenuInt(classKey, 1, 1, 4);
        String name = io.readLine(" Enter Hero Name [default 'Aldric']: ", "Aldric");
        if (name == null) {
            return Optional.empty();
        }
        return Optional.of(archetypes[idx - 1].createHero(name));
    }

    Optional<Monster> chooseTarget(Hero hero, List<Monster> targets, String heading)
            throws InvalidActionException {
        if (targets.size() == 1) {
            return Optional.of(targets.get(0));
        }
        StringBuilder sb = new StringBuilder();
        if (io.isInteractiveTty()) {
            sb.append(renderer.getPalette().boldYellow("=".repeat(79))).append('\n');
            sb.append(renderer.getPalette().boldYellow("  " + heading)).append('\n');
            sb.append(renderer.getPalette().boldYellow("=".repeat(79))).append('\n');
        } else {
            sb.append(heading).append('\n');
        }
        for (int i = 0; i < targets.size(); i++) {
            Monster m = targets.get(i);
            int dist = hero.getPosition().manhattanDistanceTo(m.getPosition());
            sb.append(
                    String.format(
                            "  [%s] %s (%d/%d HP) @ %s (dist %d)%n",
                            slotLabel(i + 1),
                            m.getName(),
                            m.getCurrentHp(),
                            m.getMaxHp(),
                            m.getPosition().formatCoord(),
                            dist));
        }
        presentModal(sb.toString());
        String raw = io.readCommand(" Target [1-" + slotLabel(targets.size()) + ", 0/ESC cancel]: ");
        if (raw == null || raw.equals("CANCEL")) {
            throw new InvalidActionException("Targeting cancelled.");
        }
        int idx = parseSlotKey(raw, targets.size());
        if (idx == 0) {
            throw new InvalidActionException("Targeting cancelled.");
        }
        return Optional.of(targets.get(idx - 1));
    }

    int chooseSpellIndex(Hero hero) throws InvalidActionException {
        List<Spell> spells = hero.getActiveSpells();
        if (spells.isEmpty()) {
            throw new InvalidActionException(hero.getName() + " has no prepared spells remaining.");
        }
        StringBuilder sb = new StringBuilder();
        if (io.isInteractiveTty()) {
            sb.append(renderer.getPalette().boldMagenta("=".repeat(79))).append('\n');
            sb.append(
                            renderer.getPalette()
                                    .boldMagenta(
                                            "  PREPARED SPELLBOOK -- "
                                                    + hero.getName()
                                                    + " (MP "
                                                    + hero.getMindPoints()
                                                    + ")"))
                    .append('\n');
            sb.append(renderer.getPalette().boldMagenta("=".repeat(79))).append('\n');
        } else {
            sb.append("Prepared Spellbook:\n");
        }
        for (int i = 0; i < spells.size(); i++) {
            Spell s = spells.get(i);
            sb.append(
                    String.format(
                            "  [%s] %-15s -- %s%n",
                            slotLabel(i + 1), s.getName(), s.getDescription()));
        }
        presentModal(sb.toString());
        String raw = io.readCommand(" Choose spell [1-" + slotLabel(spells.size()) + ", 0/ESC cancel]: ");
        if (raw == null || raw.equals("CANCEL")) {
            throw new InvalidActionException("Spell casting cancelled.");
        }
        int idx = parseSlotKey(raw, spells.size());
        if (idx == 0) {
            throw new InvalidActionException("Spell casting cancelled.");
        }
        return idx - 1;
    }

    /**
     * Picks a Teleport destination: in raw TTY mode, moves a live {@code <>} targeting cursor
     * across the board with W/A/S/D or Arrow Keys + Enter; in stream mode, parses {@code row col}.
     */
    Position chooseTeleportDestination(DungeonBoard board, HudState hud, List<String> logs)
            throws InvalidActionException {
        if (!io.isInteractiveTty()) {
            String coords = io.readLine(" Enter destination 'row col' (within 6 explored tiles): ", "");
            return parsePosition(coords);
        }

        Hero hero = board.getHero();
        Position cursor = hero.getPosition();
        String rejectionNote = "";
        while (true) {
            int dist = hero.getPosition().manhattanDistanceTo(cursor);
            boolean valid =
                    dist >= 1
                            && dist <= Teleport.MAX_RANGE
                            && board.getVisibility(cursor) != Visibility.UNEXPLORED
                            && !board.isTileOccupiedByCharacter(cursor);
            OverlayToken token =
                    valid
                            ? new OverlayToken("<>", 80, 250, 255, 22, 95, 115)
                            : new OverlayToken("XX", 255, 110, 110, 110, 25, 25);
            String hint =
                    "Teleport @ "
                            + cursor.formatCoord()
                            + " (d="
                            + dist
                            + "/"
                            + Teleport.MAX_RANGE
                            + ") "
                            + (valid ? "[VALID - ENTER]" : "[INVALID]")
                            + (rejectionNote.isEmpty() ? "" : " " + rejectionNote);
            BoardOverlay overlay =
                    new BoardOverlay(Map.of(cursor, token), hint, animations.nextFlickerPhase());
            io.renderScreen(renderer.renderFrame(board, hud, logs, overlay));
            String key = io.readCommand(" Cursor [WASD/Arrows], [ENTER] blink, [ESC/Q] cancel: ");
            if (key == null || key.equals("CANCEL") || key.equalsIgnoreCase("Q")) {
                throw new InvalidActionException("Teleport cancelled.");
            }
            if (key.equals("ENTER") || key.equals("SPACE")) {
                if (valid) {
                    return cursor;
                }
                rejectionNote = "-- Pick an explored, empty tile within 6!";
                continue;
            }
            rejectionNote = "";
            Optional<Direction> dir = Direction.fromInput(key);
            if (dir.isPresent()) {
                Position candidate = cursor.translate(dir.get());
                if (board.isInBounds(candidate)) {
                    cursor = candidate;
                }
            }
        }
    }

    void openInventoryModal(
            Hero hero, DungeonBoard board, DiceRoller dice, List<String> logs)
            throws GameRuleException {
        List<Item> items = hero.getInventory().getItems();
        if (items.isEmpty()) {
            throw new InvalidActionException("Your backpack is empty.");
        }
        StringBuilder sb = new StringBuilder();
        if (io.isInteractiveTty()) {
            sb.append(renderer.getPalette().boldCyan("=".repeat(79))).append('\n');
            sb.append(
                            renderer.getPalette()
                                    .boldCyan(
                                            "  BACKPACK ("
                                                    + items.size()
                                                    + "/12) -- Equip gear or drink potions (free action)"))
                    .append('\n');
            sb.append(renderer.getPalette().boldCyan("=".repeat(79))).append('\n');
        } else {
            sb.append("Backpack (")
                    .append(items.size())
                    .append("/12) -- Equip gear or use potions (free action):\n");
        }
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
            sb.append(
                    String.format(
                            "  [%s] %-16s%s -- %s%n",
                            slotLabel(i + 1), item.getName(), equippedTag, item.getDescription()));
        }
        presentModal(sb.toString());
        String raw =
                io.readCommand(
                        " Use/Equip item [1-" + slotLabel(items.size()) + ", 0/ESC cancel]: ");
        if (raw == null || raw.equals("CANCEL")) {
            return;
        }
        int idx = parseSlotKey(raw, items.size());
        if (idx == 0) {
            return;
        }
        Item selected = items.get(idx - 1);
        logs.add(selected.applyFromBackpack(hero, board, dice));
    }

    void showHelpModal() {
        String help = renderer.renderHelpAndLegend();
        presentModal(help);
        if (io.isInteractiveTty()) {
            io.readCommand(" Press any key to return to the dungeon...");
        }
    }

    boolean visitArmory(Hero hero, String heading) {
        String statusNote = "HP & Spellbook fully restored! Spend your gold wisely.";
        while (true) {
            StringBuilder sb = new StringBuilder();
            sb.append(renderer.getPalette().boldYellow("=".repeat(79))).append('\n');
            sb.append(renderer.getPalette().boldYellow("  THE KING'S ARMORY -- " + heading))
                    .append('\n');
            sb.append("  Hero: ")
                    .append(hero.getName())
                    .append(" (")
                    .append(hero.getArchetypeTitle())
                    .append(") | Gold: ")
                    .append(renderer.getPalette().boldYellow(hero.getGold() + "g"))
                    .append('\n');
            sb.append(renderer.getPalette().boldYellow("=".repeat(79))).append('\n');

            List<ArmoryShop.CatalogEntry> catalog = armory.getCatalog();
            for (int i = 0; i < catalog.size(); i++) {
                ArmoryShop.CatalogEntry e = catalog.get(i);
                sb.append(
                        String.format(
                                "  [%2d] %-16s (%3dg) -- %s%n",
                                i + 1, e.label(), e.price(), e.summary()));
            }
            sb.append(renderer.getPalette().cyan("-".repeat(79))).append('\n');
            sb.append("  > ").append(statusNote).append('\n');
            sb.append("  [R] Repair Armor (")
                    .append(ArmoryShop.ARMOR_REPAIR_COST)
                    .append("g)  |  [C] Continue to Next Quest  |  [Q] Quit\n");
            io.renderScreen(sb.toString());

            String raw =
                    io.readLine(
                            " Armory [enter item # 1-" + catalog.size() + ", R, C, or Q]: ", "C");
            if (raw == null || raw.trim().equalsIgnoreCase("Q")) {
                return false;
            }
            String cmd = raw.trim().toUpperCase(Locale.ROOT);
            if (cmd.equals("C") || cmd.equals("0") || cmd.isEmpty()) {
                return true;
            }
            try {
                if (cmd.equals("R")) {
                    statusNote = armory.repairEquippedArmor(hero);
                } else {
                    int idx = parseMenuInt(cmd, -1, 1, catalog.size());
                    statusNote =
                            (idx == -1)
                                    ? "Unknown Armory selection."
                                    : armory.purchaseItem(hero, idx - 1);
                }
            } catch (GameRuleException ex) {
                statusNote = "Rule: " + ex.getMessage();
            }
        }
    }

    private void presentModal(String content) {
        if (io.isInteractiveTty()) {
            io.renderScreen(content);
        } else {
            io.printBlock(content);
        }
    }

    /**
     * Maps 1-based slot numbers 1..12 to single-key labels: {@code 1..9}, {@code A=10}, {@code B=11}, {@code C=12}.
     */
    static String slotLabel(int oneBasedIndex) {
        if (oneBasedIndex >= 1 && oneBasedIndex <= 9) {
            return String.valueOf(oneBasedIndex);
        }
        return String.valueOf((char) ('A' + (oneBasedIndex - 10)));
    }

    /**
     * Parses both single-key labels ({@code 1..9, A..C}) and numeric strings ({@code 10..12}).
     * Returns {@code 0} for cancel or invalid keys.
     */
    static int parseSlotKey(String raw, int maxSlots) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        if (trimmed.equals("0") || trimmed.equals("CANCEL") || trimmed.equals("Q")) {
            return 0;
        }
        if (trimmed.length() == 1 && trimmed.charAt(0) >= 'A' && trimmed.charAt(0) <= 'Z') {
            int idx = 10 + (trimmed.charAt(0) - 'A');
            return (idx >= 1 && idx <= maxSlots) ? idx : 0;
        }
        try {
            int val = Integer.parseInt(trimmed);
            return (val >= 1 && val <= maxSlots) ? val : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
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
}
