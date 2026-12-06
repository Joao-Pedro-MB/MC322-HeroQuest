package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.StepOutcome;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.spell.SimpleHeal;
import br.unicamp.mc322.heroquest.spell.Spell;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Autonomous tactical AI Hero driver powering {@code --demo} mode so anyone (and CI) can watch
 * a complete, deterministic HeroQuest dungeon run with live ANSI frames and combat dice logs.
 */
public final class DemoAgent {

    private static final int MAX_TURNS = 120;

    private final DiceRoller dice;
    private final ConsoleRenderer renderer;
    private final PrintWriter output;

    public DemoAgent(DiceRoller dice, ConsoleRenderer renderer, PrintWriter output) {
        this.dice = dice;
        this.renderer = renderer;
        this.output = output;
    }

    public QuestResult runDemo(HeroArchetype archetype) {
        Hero hero = GameEngine.createHeroByArchetype(archetype, "Demo " + archetype.displayName());
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);
        List<String> logs = new ArrayList<>();
        logs.add("AUTO-DEMO: " + board.getQuestBriefing());

        output.println(renderer.renderTitleBanner());
        output.println(renderer.renderFrame(board, 1, false, false, logs));
        output.flush();

        int turn = 1;
        while (hero.isAlive() && turn <= MAX_TURNS) {
            hero.clearTurnDefenseBuff();
            if (hero.consumeStunTurn()) {
                logs.add(hero.getName() + " is STUNNED and skips this turn!");
                runMonsters(board, logs);
                turn++;
                continue;
            }

            // Free interaction with chests or shrines on/adjacent to Hero
            interactAdjacentProps(board, logs);

            // Drink potion if wounded
            if (hero.getCurrentHp() <= hero.getMaxHp() / 2) {
                Optional<HealingPotion> potion = hero.getInventory().findFirst(HealingPotion.class);
                if (potion.isPresent()) {
                    try {
                        logs.add(hero.useConsumable(potion.get(), board, dice));
                    } catch (GameRuleException ignored) {
                        // ignore
                    }
                }
            }

            // Movement phase toward nearest alive monster or unlocked Exit Stairs
            Optional<Position> goal = chooseGoal(board);
            List<Integer> rolls = dice.rollMovementDice(2);
            int steps = rolls.stream().mapToInt(Integer::intValue).sum() + hero.getMovementBonus();
            logs.add(
                    "Turn "
                            + turn
                            + ": "
                            + hero.getName()
                            + " rolled movement 2d6="
                            + rolls
                            + " -> "
                            + steps
                            + " steps.");

            for (int s = 0; s < steps && hero.isAlive() && goal.isPresent(); s++) {
                Position target = goal.get();
                if (hero.getPosition().equals(target)) {
                    break;
                }
                if (board.getCharacterAt(target).isPresent()
                        && hero.getPosition().manhattanDistanceTo(target) == 1
                        && board.hasLineOfSight(hero.getPosition(), target)) {
                    break;
                }
                Optional<Position> next = board.findNextStepBfs(hero.getPosition(), target, true);
                if (next.isEmpty()) {
                    break;
                }
                Direction dir = directionBetween(hero.getPosition(), next.get());
                if (dir == null) {
                    break;
                }
                // Avoid stepping on already-revealed active trap when possible
                Optional<PropEntity> propOnNext = board.getPropAt(next.get());
                if (propOnNext.isPresent()
                        && propOnNext.get() instanceof Trap trap
                        && trap.isRevealed()
                        && trap.isActive()) {
                    break;
                }
                try {
                    StepOutcome step = board.moveHeroStep(dir, dice);
                    logs.addAll(step.events());
                    interactAdjacentProps(board, logs);
                    if (step.haltedMovement()) {
                        break;
                    }
                } catch (GameRuleException e) {
                    break;
                }
            }

            // Check exit completion
            if (board.isExitUnlocked()
                    && board.findExitStairsPosition()
                            .map(exit -> exit.equals(hero.getPosition()))
                            .orElse(false)) {
                output.println(renderer.renderFrame(board, turn, true, true, logs));
                output.println(renderer.renderVictoryBanner(hero, board.getQuestTitle()));
                output.flush();
                return QuestResult.VICTORY;
            }

            // Action phase: heal -> disarm adjacent trap -> attack/spell/ability -> search
            performBestAction(board, logs);

            // Print periodic snapshots (every 4 turns or on major events)
            if (turn % 4 == 0) {
                output.println(renderer.renderFrame(board, turn, true, true, logs));
                output.flush();
            }

            if (hero.isAlive()) {
                runMonsters(board, logs);
            }
            turn++;
        }

        output.println(renderer.renderFrame(board, turn, true, true, logs));
        if (!hero.isAlive()) {
            output.println(renderer.renderDefeatBanner(hero));
            output.flush();
            return QuestResult.DEFEAT;
        }
        output.println(renderer.renderVictoryBanner(hero, board.getQuestTitle() + " (Demo Complete)"));
        output.flush();
        return QuestResult.VICTORY;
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

    private void performBestAction(DungeonBoard board, List<String> logs) {
        Hero hero = board.getHero();

        // 1. Cast Simple Heal if wounded
        if (hero.getCurrentHp() <= hero.getMaxHp() / 2) {
            for (int i = 0; i < hero.getActiveSpells().size(); i++) {
                if (hero.getActiveSpells().get(i) instanceof SimpleHeal) {
                    try {
                        SpellEffectResult res = hero.castSpell(i, null, board, dice);
                        logs.addAll(res.logLines());
                        return;
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }
        }

        // 2. Disarm adjacent revealed trap
        for (Direction dir : Direction.values()) {
            if (!board.getEdge(hero.getPosition(), dir).blocksMovement(false)) {
                Position adj = hero.getPosition().translate(dir);
                Optional<PropEntity> prop = board.getPropAt(adj);
                if (prop.isPresent()
                        && prop.get() instanceof Trap trap
                        && trap.isRevealed()
                        && trap.isActive()) {
                    try {
                        logs.add(trap.attemptDisarm(hero, dice));
                        return;
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }
        }

        // 3. Cast offensive spell on visible enemy within range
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
                        SpellEffectResult res =
                                hero.castSpell(i, spellTarget.get().getPosition(), board, dice);
                        logs.addAll(res.logLines());
                        return;
                    } catch (GameRuleException ignored) {
                        // continue
                    }
                }
            }
        }

        // 4. Use Class Ability if ready and beneficial
        if (hero.isClassAbilityReady() && !board.getVisibleAliveMonsters().isEmpty()) {
            try {
                logs.addAll(hero.useClassAbility(board, dice));
                return;
            } catch (GameRuleException ignored) {
                // ability conditions not met yet
            }
        }

        // 5. Attack enemy in weapon range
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
                CombatResult res = hero.attackTarget(meleeTarget.get(), board, dice);
                logs.addAll(res.formatLogLines());
                return;
            } catch (GameRuleException ignored) {
                // continue
            }
        }

        // 6. Search area if nothing else to do
        logs.addAll(board.searchNearby(hero));
    }

    private void interactAdjacentProps(DungeonBoard board, List<String> logs) {
        Hero hero = board.getHero();
        List<Position> spots = new ArrayList<>();
        spots.add(hero.getPosition());
        for (Direction d : Direction.values()) {
            if (!board.getEdge(hero.getPosition(), d).blocksMovement(false)) {
                spots.add(hero.getPosition().translate(d));
            }
        }
        for (Position p : spots) {
            Optional<PropEntity> prop = board.getPropAt(p);
            if (prop.isEmpty()) {
                continue;
            }
            try {
                if (prop.get() instanceof TreasureChest chest && !chest.isOpened()) {
                    logs.add(chest.open(hero, dice));
                } else if (prop.get() instanceof AncientShrine shrine
                        && !shrine.isUsed()
                        && hero.getCurrentHp() < hero.getMaxHp()) {
                    logs.add(shrine.bless(hero));
                }
            } catch (GameRuleException ignored) {
                // ignore
            }
        }
    }

    private void runMonsters(DungeonBoard board, List<String> logs) {
        Hero hero = board.getHero();
        for (Monster m : new ArrayList<>(board.getAliveMonsters())) {
            if (!hero.isAlive()) {
                break;
            }
            logs.addAll(m.takeTurn(board, hero, dice));
        }
        board.updateVisibility();
    }

    private Direction directionBetween(Position from, Position to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        for (Direction d : Direction.values()) {
            if (d.deltaRow() == dr && d.deltaCol() == dc) {
                return d;
            }
        }
        return null;
    }
}
