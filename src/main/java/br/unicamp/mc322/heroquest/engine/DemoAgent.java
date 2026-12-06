package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.StepOutcome;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.PropInteraction;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import br.unicamp.mc322.heroquest.spell.SpellVisualType;
import br.unicamp.mc322.heroquest.ui.AnimationDirector;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import br.unicamp.mc322.heroquest.ui.HudState;
import br.unicamp.mc322.heroquest.ui.LineStreamIO;
import br.unicamp.mc322.heroquest.ui.TerminalIO;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Autonomous tactical AI Hero driver powering {@code --demo} mode.
 * Uses tactical ranged spacing for casters/archers, animates step-by-step live in an interactive
 * TTY with torchlight and combat effects, or runs instantaneously in non-TTY CI / test streams.
 */
public final class DemoAgent {

    private static final int MAX_TURNS = 120;

    private final DiceRoller dice;
    private final ConsoleRenderer renderer;
    private final TerminalIO io;
    private final AnimationDirector animations;
    private String lastOutcomeBanner = "";

    public DemoAgent(
            DiceRoller dice,
            ConsoleRenderer renderer,
            TerminalIO io,
            AnimationDirector animations) {
        this.dice = dice;
        this.renderer = renderer;
        this.io = io;
        this.animations = animations;
    }

    /**
     * Convenience constructor for non-TTY tests and scripted runs.
     */
    public DemoAgent(DiceRoller dice, ConsoleRenderer renderer, PrintWriter output) {
        this(new LineStreamIO(new BufferedReader(new StringReader("")), output), dice, renderer);
    }

    private DemoAgent(TerminalIO sharedIo, DiceRoller dice, ConsoleRenderer renderer) {
        this(dice, renderer, sharedIo, new AnimationDirector(sharedIo, renderer, 0.0));
    }

    public String getLastOutcomeBanner() {
        return lastOutcomeBanner;
    }

    public QuestResult runDemo(HeroArchetype archetype) {
        Hero hero = archetype.createHero("Demo " + archetype.displayName());
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);
        List<String> logs = new ArrayList<>();
        logs.add("AUTO-DEMO: " + board.getQuestBriefing());

        if (!io.isInteractiveTty()) {
            io.printBlock(renderer.renderTitleBanner());
        }
        animations.renderSteadyFrame(board, HudState.simple(1, false, false), logs);

        int turn = 1;
        String lastDice = "";
        while (hero.isAlive() && turn <= MAX_TURNS) {
            hero.clearTurnDefenseBuff();
            if (hero.consumeStunTurn()) {
                logs.add(hero.getName() + " is STUNNED and skips this turn!");
                runMonsters(board, new HudState(turn, 0, 0, true, true, lastDice), logs);
                turn++;
                continue;
            }

            interactAdjacentProps(board, logs);

            if (hero.getCurrentHp() <= hero.getMaxHp() / 2) {
                Optional<HealingPotion> potion = hero.getInventory().findFirst(HealingPotion.class);
                if (potion.isPresent()) {
                    try {
                        logs.add(hero.useConsumable(potion.get(), board, dice));
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }

            boolean actionDone = false;
            boolean prefersRange = hasOffensiveRangedCapability(hero);

            // Ranged casters & archers strike before advancing if an enemy is already in LOS range
            if (prefersRange && !board.getVisibleAliveMonsters().isEmpty()) {
                ActionOutcome preAct =
                        performBestAction(
                                board, new HudState(turn, 0, 0, false, false, lastDice), logs, lastDice, false);
                actionDone = preAct.acted();
                lastDice = preAct.diceBanner();
            }

            Optional<Position> goal = chooseGoal(board);
            List<Integer> rolls = dice.rollMovementDice(2);
            int maxSteps = rolls.stream().mapToInt(Integer::intValue).sum() + hero.getMovementBonus();
            int remaining = maxSteps;
            lastDice = "2d6=" + rolls + " (" + maxSteps + " steps)";
            logs.add("Turn " + turn + ": " + hero.getName() + " rolled " + lastDice + ".");

            int desiredStandOff = prefersRange ? 3 : 1;
            for (int s = 0; s < maxSteps && hero.isAlive() && goal.isPresent(); s++) {
                Position target = goal.get();
                if (hero.getPosition().equals(target)) {
                    break;
                }
                int distToTarget = hero.getPosition().manhattanDistanceTo(target);
                if (board.getCharacterAt(target).isPresent()
                        && distToTarget <= desiredStandOff
                        && board.hasLineOfSight(hero.getPosition(), target)) {
                    break;
                }
                Optional<Position> next = board.findNextStepBfs(hero.getPosition(), target, true);
                if (next.isEmpty()) {
                    break;
                }
                Direction dir = Direction.between(hero.getPosition(), next.get()).orElse(null);
                if (dir == null) {
                    break;
                }
                if (board.getPropAt(next.get()).map(PropEntity::isRevealedActiveHazard).orElse(false)) {
                    break;
                }
                try {
                    StepOutcome step = board.moveHeroStep(dir, dice);
                    logs.addAll(step.events());
                    remaining--;
                    interactAdjacentProps(board, logs);
                    if (io.isInteractiveTty()) {
                        animations.renderSteadyFrame(
                                board,
                                new HudState(turn, remaining, maxSteps, true, actionDone, lastDice),
                                logs);
                        io.pauseMillis(75);
                    }
                    if (step.haltedMovement()) {
                        break;
                    }
                } catch (GameRuleException e) {
                    break;
                }
            }

            HudState actHud = new HudState(turn, remaining, maxSteps, true, actionDone, lastDice);
            if (board.isExitUnlocked()
                    && board.findExitStairsPosition()
                            .map(exit -> exit.equals(hero.getPosition()))
                            .orElse(false)) {
                return finishDemo(board, actHud, logs, QuestResult.VICTORY, board.getQuestTitle());
            }

            if (!actionDone) {
                ActionOutcome postAct = performBestAction(board, actHud, logs, lastDice, true);
                lastDice = postAct.diceBanner();
            }

            HudState endHud = new HudState(turn, 0, maxSteps, true, true, lastDice);
            if (io.isInteractiveTty() || turn % 4 == 0) {
                animations.renderSteadyFrame(board, endHud, logs);
            }

            if (hero.isAlive()) {
                runMonsters(board, endHud, logs);
            }
            turn++;
        }

        HudState finalHud = new HudState(turn, 0, 0, true, true, lastDice);
        if (!hero.isAlive()) {
            return finishDemo(board, finalHud, logs, QuestResult.DEFEAT, board.getQuestTitle());
        }
        return finishDemo(
                board, finalHud, logs, QuestResult.VICTORY, board.getQuestTitle() + " (Demo Complete)");
    }

    private QuestResult finishDemo(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            QuestResult result,
            String title) {
        Hero hero = board.getHero();
        String banner =
                result == QuestResult.VICTORY
                        ? renderer.renderVictoryBanner(hero, title)
                        : renderer.renderDefeatBanner(hero);
        lastOutcomeBanner = banner;
        animations.renderSteadyFrame(board, hud, logs);
        io.printBlock(banner);
        if (io.isInteractiveTty()) {
            io.pauseMillis(1200);
        }
        return result;
    }

    private boolean hasOffensiveRangedCapability(Hero hero) {
        boolean hasRangedSpell = hero.getActiveSpells().stream().anyMatch(Spell::requiresEnemyTarget);
        return hasRangedSpell || hero.getMaxAttackRange() > 1;
    }

    private Optional<Position> chooseGoal(DungeonBoard board) {
        Hero hero = board.getHero();
        if (board.isExitUnlocked()) {
            return board.findExitStairsPosition();
        }
        return board.getAliveMonsters().stream()
                .min(
                        Comparator.comparingInt(
                                m -> hero.getPosition().manhattanDistanceTo(m.getPosition())))
                .map(Monster::getPosition);
    }

    private ActionOutcome performBestAction(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            String currentDice,
            boolean allowSearchFallback) {
        Hero hero = board.getHero();

        if (hero.getCurrentHp() <= hero.getMaxHp() / 2) {
            for (int i = 0; i < hero.getActiveSpells().size(); i++) {
                if (hero.getActiveSpells().get(i).getVisualType() == SpellVisualType.SELF_LIGHT) {
                    try {
                        SpellEffectResult res = hero.castSpell(i, null, board, dice);
                        logs.addAll(res.logLines());
                        animations.animateSpell(
                                SpellVisualType.SELF_LIGHT,
                                board,
                                hud,
                                logs,
                                hero.getPosition(),
                                hero.getPosition());
                        return new ActionOutcome(true, currentDice);
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }
        }

        for (PropEntity prop : board.getNearbyProps(hero.getPosition())) {
            if (prop.isRevealedActiveHazard()) {
                try {
                    Optional<String> disarmed = prop.tryDisarm(hero, dice);
                    if (disarmed.isPresent()) {
                        logs.add(disarmed.get());
                        return new ActionOutcome(true, currentDice);
                    }
                } catch (GameRuleException ignored) {
                    // continue
                }
            }
        }

        Optional<Monster> spellTarget =
                board.getVisibleAliveMonsters().stream()
                        .filter(m -> hero.getPosition().manhattanDistanceTo(m.getPosition()) <= 5)
                        .filter(m -> board.hasLineOfSight(hero.getPosition(), m.getPosition()))
                        .min(
                                Comparator.comparingInt(
                                        m -> hero.getPosition().manhattanDistanceTo(m.getPosition())));
        if (spellTarget.isPresent()) {
            for (int i = 0; i < hero.getActiveSpells().size(); i++) {
                Spell s = hero.getActiveSpells().get(i);
                if (s.requiresEnemyTarget()) {
                    try {
                        Position tPos = spellTarget.get().getPosition();
                        SpellEffectResult res = hero.castSpell(i, tPos, board, dice);
                        logs.addAll(res.logLines());
                        animations.animateSpell(
                                s.getVisualType(), board, hud, logs, hero.getPosition(), tPos);
                        return new ActionOutcome(true, currentDice);
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }
        }

        if (hero.isClassAbilityReady() && !board.getVisibleAliveMonsters().isEmpty()) {
            try {
                logs.addAll(hero.useClassAbility(board, dice));
                animations.animateClassAbility(
                        hero.getArchetype(), board, hud, logs, hero.getPosition());
                return new ActionOutcome(true, currentDice);
            } catch (GameRuleException ignored) {
                // ability conditions not met yet
            }
        }

        Optional<Monster> meleeTarget =
                board.getAliveMonsters().stream()
                        .filter(
                                m ->
                                        hero.canAttackAtDistance(
                                                hero.getPosition().manhattanDistanceTo(m.getPosition())))
                        .filter(m -> board.hasLineOfSight(hero.getPosition(), m.getPosition()))
                        .min(Comparator.comparingInt(Monster::getCurrentHp));
        if (meleeTarget.isPresent()) {
            try {
                animations.animateAttack(
                        board, hud, logs, hero.getPosition(), meleeTarget.get().getPosition());
                CombatResult res = hero.attackTarget(meleeTarget.get(), board, dice);
                logs.addAll(res.formatLogLines());
                return new ActionOutcome(true, GameEngine.formatCombatBanner(res));
            } catch (GameRuleException ignored) {
                // continue
            }
        }

        if (allowSearchFallback) {
            animations.animateSearchPulse(board, hud, logs, hero.getPosition());
            logs.addAll(board.searchNearby(hero));
            return new ActionOutcome(true, currentDice);
        }
        return new ActionOutcome(false, currentDice);
    }

    private void interactAdjacentProps(DungeonBoard board, List<String> logs) {
        Hero hero = board.getHero();
        for (PropEntity prop : board.getNearbyProps(hero.getPosition())) {
            if (prop.isExitStairs()) {
                continue;
            }
            try {
                Optional<PropInteraction> res = prop.interact(hero, dice, false);
                res.ifPresent(r -> logs.add(r.message()));
            } catch (GameRuleException ignored) {
                // ignore
            }
        }
    }

    private void runMonsters(DungeonBoard board, HudState hud, List<String> logs) {
        GameEngine.runMonsterTurnPhase(board, dice, hud, logs, animations);
    }

    private record ActionOutcome(boolean acted, String diceBanner) {}
}
