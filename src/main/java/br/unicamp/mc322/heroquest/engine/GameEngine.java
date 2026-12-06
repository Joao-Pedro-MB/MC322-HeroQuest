package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.board.StepOutcome;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.monster.MonsterActionObserver;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.PropInteraction;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import br.unicamp.mc322.heroquest.ui.AnimationDirector;
import br.unicamp.mc322.heroquest.ui.BoardOverlay;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import br.unicamp.mc322.heroquest.ui.HudState;
import br.unicamp.mc322.heroquest.ui.LineStreamIO;
import br.unicamp.mc322.heroquest.ui.TerminalIO;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Cohesive real-time CLI turn loop coordinator.
 * Repaints the screen after every individual hero move and animates visible monster steps,
 * weapon arcs, projectiles, spells, and dice rolls via {@link TerminalIO} and {@link AnimationDirector}.
 */
public final class GameEngine {

    private final TerminalIO io;
    private final DiceRoller dice;
    private final ConsoleRenderer renderer;
    private final AnimationDirector animations;
    private final SessionMenus menus;
    private String lastOutcomeBanner = "";

    public GameEngine(
            TerminalIO io,
            DiceRoller dice,
            ConsoleRenderer renderer,
            AnimationDirector animations) {
        this.io = io;
        this.dice = dice;
        this.renderer = renderer;
        this.animations = animations;
        this.menus = new SessionMenus(io, renderer, animations);
    }

    /**
     * Convenience constructor for stream-based tests and scripted CLI sessions, sharing one {@link LineStreamIO}.
     */
    public GameEngine(
            BufferedReader input,
            PrintWriter output,
            DiceRoller dice,
            ConsoleRenderer renderer) {
        this(new LineStreamIO(input, output), dice, renderer);
    }

    private GameEngine(TerminalIO sharedIo, DiceRoller dice, ConsoleRenderer renderer) {
        this(sharedIo, dice, renderer, new AnimationDirector(sharedIo, renderer, 0.0));
    }

    public String getLastOutcomeBanner() {
        return lastOutcomeBanner;
    }

    public void runInteractiveSession() {
        Optional<Integer> modeChoice = menus.promptGameMode();
        if (modeChoice.isEmpty()) {
            io.printBlock("Farewell, adventurer!");
            return;
        }
        Optional<Hero> heroOpt = menus.promptCreateHero();
        if (heroOpt.isEmpty()) {
            io.printBlock("Farewell, adventurer!");
            return;
        }
        Hero hero = heroOpt.get();

        switch (modeChoice.get()) {
            case 1 -> runCampaign(hero);
            case 2 -> playQuest(CampaignFactory.createClassicDungeon(hero));
            default -> playQuest(CampaignFactory.createProceduralDungeon(hero, dice));
        }
    }

    private void runCampaign(Hero hero) {
        if (playQuest(CampaignFactory.createQuest1TheTrial(hero)) != QuestResult.VICTORY) {
            return;
        }
        hero.prepareForNextQuest();
        if (!menus.visitArmory(hero, "Between Quest 1 and Quest 2")) {
            return;
        }

        if (playQuest(CampaignFactory.createQuest2ForgottenCrypts(hero, dice))
                != QuestResult.VICTORY) {
            return;
        }
        hero.prepareForNextQuest();
        if (!menus.visitArmory(hero, "Final Preparations Before Zargon's Sanctum")) {
            return;
        }

        if (playQuest(CampaignFactory.createQuest3ZargonsSanctum(hero)) == QuestResult.VICTORY) {
            String banner =
                    renderer.renderVictoryBanner(
                            hero, "CAMPAIGN COMPLETE -- ZARGON'S SANCTUM VANQUISHED!");
            lastOutcomeBanner = banner;
            presentEndScreen(banner);
        }
    }

    public QuestResult playQuest(DungeonBoard board) {
        Hero hero = board.getHero();
        List<String> logs = new ArrayList<>();
        logs.add(board.getQuestBriefing());
        int turn = 1;
        String lastDiceBanner = "";

        while (hero.isAlive()) {
            hero.clearTurnDefenseBuff();
            TurnMovement movement = new TurnMovement();
            boolean actionDone = false;

            if (hero.consumeStunTurn()) {
                logs.add(hero.getName() + " is STUNNED and skips this turn!");
                HudState stunnedHud = new HudState(turn, 0, 0, true, true, lastDiceBanner);
                runMonsterPhase(board, stunnedHud, logs);
                turn++;
                continue;
            }

            boolean endHeroTurn = false;
            while (!endHeroTurn && hero.isAlive()) {
                HudState hud = movement.toHud(turn, actionDone, lastDiceBanner);

                if (isImmediateMonsterClearVictory(board)) {
                    return finishQuest(board, hud, logs, true);
                }

                animations.renderSteadyFrame(board, hud, logs);
                String raw = io.readCommand(io.isInteractiveTty() ? " Key> " : " Command: ");
                if (raw == null) {
                    return QuestResult.QUIT;
                }
                String cmd = raw.trim().toUpperCase(Locale.ROOT);
                if (cmd.isEmpty() || cmd.equals("ENTER") || cmd.equals("CANCEL")) {
                    continue;
                }

                try {
                    boolean isDirectMoveKey =
                            io.isInteractiveTty()
                                    ? (cmd.equals("W") || cmd.equals("A") || cmd.equals("S") || cmd.equals("D"))
                                    : (cmd.equals("W") || cmd.equals("N"));

                    if (isDirectMoveKey) {
                        lastDiceBanner = ensureMovementRolled(board, movement, hud, logs, lastDiceBanner);
                        if (movement.stepsRemaining <= 0) {
                            throw new InvalidActionException(
                                    "No movement steps left this turn. Act or press [Space/E] to End Turn.");
                        }
                        Direction dir = Direction.fromInput(cmd).orElseThrow();
                        StepOutcome step = board.moveHeroStep(dir, dice);
                        logs.addAll(step.events());
                        movement.consumeStep(step.haltedMovement());
                        continue;
                    }

                    switch (cmd) {
                        case "M" -> {
                            lastDiceBanner =
                                    ensureMovementRolled(board, movement, hud, logs, lastDiceBanner);
                            if (!io.isInteractiveTty()) {
                                runLineModeMovementLoop(
                                        board, turn, movement, actionDone, lastDiceBanner, logs);
                            }
                        }
                        case "1", "X", "A" -> {
                            requireActionReady(actionDone);
                            lastDiceBanner = runAttackAction(board, hud, logs);
                            actionDone = true;
                        }
                        case "2", "C" -> {
                            requireActionReady(actionDone);
                            runCastSpellAction(board, hud, logs);
                            actionDone = true;
                        }
                        case "3", "Z", "S" -> {
                            requireActionReady(actionDone);
                            animations.animateSearchPulse(board, hud, logs, hero.getPosition());
                            logs.addAll(board.searchNearby(hero));
                            actionDone = true;
                        }
                        case "4", "T", "D" -> {
                            requireActionReady(actionDone);
                            runDisarmTrapAction(board, logs);
                            actionDone = true;
                        }
                        case "5", "U" -> {
                            requireActionReady(actionDone);
                            runClassAbility(board, hud, logs);
                            actionDone = true;
                        }
                        case "6", "I" -> menus.openInventoryModal(hero, board, dice, logs);
                        case "7", "F" -> {
                            if (runInteractProp(board, logs)) {
                                return finishQuest(
                                        board,
                                        movement.toHud(turn, actionDone, lastDiceBanner),
                                        logs,
                                        true);
                            }
                        }
                        case "9", "E", "SPACE" -> endHeroTurn = true;
                        case "H", "?" -> menus.showHelpModal();
                        case "Q" -> {
                            io.printBlock("Exiting dungeon. Until next quest!");
                            return QuestResult.QUIT;
                        }
                        default -> logs.add("Unknown command '" + raw + "'. Press [H] for help.");
                    }
                } catch (GameRuleException ex) {
                    logs.add("Rule: " + ex.getMessage());
                }

                if (isImmediateMonsterClearVictory(board)) {
                    return finishQuest(
                            board, movement.toHud(turn, actionDone, lastDiceBanner), logs, true);
                }
            }

            if (!hero.isAlive()) {
                break;
            }
            HudState monsterHud = new HudState(turn, 0, movement.maxSteps, true, true, lastDiceBanner);
            runMonsterPhase(board, monsterHud, logs);
            turn++;
        }

        return finishQuest(
                board, new HudState(turn, 0, 0, true, true, lastDiceBanner), logs, false);
    }

    private QuestResult finishQuest(
            DungeonBoard board, HudState hud, List<String> logs, boolean victory) {
        Hero hero = board.getHero();
        String banner =
                victory
                        ? renderer.renderVictoryBanner(hero, board.getQuestTitle())
                        : renderer.renderDefeatBanner(hero);
        lastOutcomeBanner = banner;

        if (io.isInteractiveTty()) {
            String frame =
                    renderer.renderFrame(
                                    board,
                                    hud,
                                    logs,
                                    BoardOverlay.withFlicker(animations.nextFlickerPhase()))
                            + "\n"
                            + banner;
            io.renderScreen(frame);
            io.readCommand(" Press any key to continue...");
        } else {
            animations.renderSteadyFrame(board, hud, logs);
            io.printBlock(banner);
        }
        return victory ? QuestResult.VICTORY : QuestResult.DEFEAT;
    }

    private void presentEndScreen(String banner) {
        if (io.isInteractiveTty()) {
            io.renderScreen("\n" + banner + "\n");
            io.readCommand(" Press any key to finish...");
        } else {
            io.printBlock(banner);
        }
    }

    private String ensureMovementRolled(
            DungeonBoard board,
            TurnMovement movement,
            HudState hud,
            List<String> logs,
            String currentDiceBanner) {
        if (movement.rolled) {
            return currentDiceBanner;
        }
        Hero hero = board.getHero();
        List<Integer> rolls = dice.rollMovementDice(2);
        int bonus = hero.getMovementBonus();
        int total = rolls.stream().mapToInt(Integer::intValue).sum() + bonus;
        movement.initialize(total);
        String banner = formatMovementBanner(rolls, bonus, total);
        logs.add(hero.getName() + " rolled " + banner + ".");
        animations.animateMovementRoll(board, hud, logs, rolls, bonus);
        return banner;
    }

    private void requireActionReady(boolean actionDone) throws InvalidActionException {
        if (actionDone) {
            throw new InvalidActionException("You already used your Action this turn.");
        }
    }

    /**
     * Line-mode movement loop that repaints the board after EVERY individual step in a move chain.
     */
    private void runLineModeMovementLoop(
            DungeonBoard board,
            int turn,
            TurnMovement movement,
            boolean actionDone,
            String lastDiceBanner,
            List<String> logs) {
        Hero hero = board.getHero();
        while (movement.stepsRemaining > 0 && hero.isAlive()) {
            animations.renderSteadyFrame(board, movement.toHud(turn, actionDone, lastDiceBanner), logs);
            String moveInput =
                    io.readCommand(
                            " Move ["
                                    + movement.stepsRemaining
                                    + " left] (W/A/S/D, chains like 'ddss', or P stop): ");
            if (moveInput == null) {
                movement.stepsRemaining = 0;
                return;
            }
            String trimmed = moveInput.trim().toUpperCase(Locale.ROOT);
            if (trimmed.isEmpty() || trimmed.equals("P") || trimmed.equals("0")) {
                logs.add(
                        hero.getName()
                                + " stopped moving with "
                                + movement.stepsRemaining
                                + " step(s) unused.");
                movement.stepsRemaining = 0;
                return;
            }

            for (int i = 0; i < trimmed.length() && movement.stepsRemaining > 0 && hero.isAlive(); i++) {
                String ch = String.valueOf(trimmed.charAt(i));
                if (ch.equals("P")) {
                    movement.stepsRemaining = 0;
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
                    movement.consumeStep(step.haltedMovement());
                    animations.renderSteadyFrame(
                            board, movement.toHud(turn, actionDone, lastDiceBanner), logs);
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

    private String runAttackAction(DungeonBoard board, HudState hud, List<String> logs)
            throws GameRuleException {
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

        Monster target = menus.chooseTarget(hero, targets, "Select target to attack:").orElseThrow();
        animations.animateAttack(board, hud, logs, hero.getPosition(), target.getPosition());
        CombatResult result = hero.attackTarget(target, board, dice);
        logs.addAll(result.formatLogLines());
        return formatCombatBanner(result);
    }

    private void runCastSpellAction(DungeonBoard board, HudState hud, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        int idx = menus.chooseSpellIndex(hero);
        Spell chosen = hero.getActiveSpells().get(idx);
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
                        "No enemy in LOS within range "
                                + chosen.getMaxRange()
                                + " for "
                                + chosen.getName()
                                + ".");
            }
            targetPos =
                    menus.chooseTarget(hero, targets, "Choose target for " + chosen.getName() + ":")
                            .orElseThrow()
                            .getPosition();
        } else if (chosen.requiresTileTarget()) {
            targetPos = menus.chooseTeleportDestination(board, hud, logs);
        }

        Position origin = hero.getPosition();
        SpellEffectResult result = hero.castSpell(idx, targetPos, board, dice);
        logs.addAll(result.logLines());
        animations.animateSpell(chosen.getVisualType(), board, hud, logs, origin, targetPos);
    }

    private void runClassAbility(DungeonBoard board, HudState hud, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        Position origin = hero.getPosition();
        logs.addAll(hero.useClassAbility(board, dice));
        animations.animateClassAbility(hero.getArchetype(), board, hud, logs, origin);
    }

    private void runDisarmTrapAction(DungeonBoard board, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        for (PropEntity prop : board.getNearbyProps(hero.getPosition())) {
            Optional<String> disarmed = prop.tryDisarm(hero, dice);
            if (disarmed.isPresent()) {
                logs.add(disarmed.get());
                return;
            }
        }
        throw new InvalidActionException(
                "No revealed active trap adjacent to "
                        + hero.getName()
                        + ". Use [3/Z] Search first!");
    }

    private boolean runInteractProp(DungeonBoard board, List<String> logs)
            throws GameRuleException {
        Hero hero = board.getHero();
        boolean exitUnlocked = board.isExitUnlocked();
        for (PropEntity prop : board.getNearbyProps(hero.getPosition())) {
            Optional<PropInteraction> interaction = prop.interact(hero, dice, exitUnlocked);
            if (interaction.isPresent()) {
                logs.add(interaction.get().message());
                return interaction.get().completesQuest();
            }
        }
        throw new InvalidActionException(
                "No unopened Chest [$$], active Shrine [++], or Exit Stairs [>>] here or adjacent.");
    }

    private void runMonsterPhase(DungeonBoard board, HudState hud, List<String> logs) {
        runMonsterTurnPhase(board, dice, hud, logs, animations);
    }

    static void runMonsterTurnPhase(
            DungeonBoard board,
            DiceRoller dice,
            HudState hud,
            List<String> logs,
            AnimationDirector animations) {
        Hero hero = board.getHero();
        MonsterActionObserver observer =
                new MonsterActionObserver() {
                    @Override
                    public void onMonsterStepped(Monster monster, Position from, Position to) {
                        animations.animateVisibleMonsterStep(board, hud, logs, monster);
                    }

                    @Override
                    public void onMonsterActed(
                            Monster monster, Position targetPos, List<String> actionLogs) {
                        if (board.getVisibility(monster.getPosition()) == Visibility.VISIBLE
                                || targetPos.equals(hero.getPosition())) {
                            if (monster.getPosition().manhattanDistanceTo(targetPos) > 1) {
                                animations.animateArcaneBolt(
                                        board, hud, logs, monster.getPosition(), targetPos, false);
                            } else {
                                animations.animateMeleeStrike(board, hud, logs, targetPos);
                            }
                        }
                    }
                };

        for (Monster monster : new ArrayList<>(board.getAliveMonsters())) {
            if (!hero.isAlive()) {
                break;
            }
            logs.addAll(monster.takeTurn(board, hero, dice, observer));
        }
        board.updateVisibility();
    }

    static String formatCombatBanner(CombatResult result) {
        return "ATK "
                + result.attackRoll().formatFaces()
                + " vs DEF "
                + result.defenseRoll().formatFaces()
                + " => "
                + result.damageDealt()
                + " DMG";
    }

    private boolean isImmediateMonsterClearVictory(DungeonBoard board) {
        return board.getObjective() == QuestObjective.CLEAR_ALL_MONSTERS
                && board.getAliveMonsters().isEmpty();
    }

    private String formatMovementBanner(List<Integer> rolls, int bonus, int total) {
        String bonusText = bonus > 0 ? " +" + bonus + " Grace" : "";
        return "2d6=" + rolls + bonusText + " (" + total + " steps)";
    }

    public static Hero createHeroByArchetype(HeroArchetype archetype, String name) {
        return archetype.createHero(name);
    }

    private static final class TurnMovement {
        private boolean rolled;
        private int maxSteps;
        private int stepsRemaining;

        private void initialize(int totalSteps) {
            this.rolled = true;
            this.maxSteps = totalSteps;
            this.stepsRemaining = totalSteps;
        }

        private void consumeStep(boolean halted) {
            this.stepsRemaining = halted ? 0 : Math.max(0, this.stepsRemaining - 1);
        }

        private HudState toHud(int turn, boolean actionDone, String diceBanner) {
            return new HudState(turn, stepsRemaining, maxSteps, rolled, actionDone, diceBanner);
        }
    }
}
