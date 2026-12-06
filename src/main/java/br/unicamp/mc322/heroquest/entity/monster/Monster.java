package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Team;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Abstract Monster base class encapsulating Zargon's minions, aggro alertness, gold bounties,
 * and shared BFS pathfinding / kiting helpers overridden by each monster archetype.
 */
public abstract class Monster extends Character {

    private final int movementPoints;
    private final int goldReward;
    private final boolean boss;
    private boolean alerted;

    protected Monster(
            Position initialPosition,
            String name,
            String archetypeTitle,
            int baseAttackDice,
            int baseDefenseDice,
            int maxHp,
            int mindPoints,
            int movementPoints,
            int goldReward,
            boolean boss) {
        super(
                initialPosition,
                name,
                archetypeTitle,
                baseAttackDice,
                baseDefenseDice,
                maxHp,
                mindPoints);
        if (movementPoints < 0 || goldReward < 0) {
            throw new IllegalArgumentException("movementPoints and goldReward must be >= 0");
        }
        this.movementPoints = movementPoints;
        this.goldReward = goldReward;
        this.boss = boss;
    }

    @Override
    public Team getTeam() {
        return Team.MONSTER;
    }

    public int getMovementPoints() {
        return movementPoints;
    }

    public int getGoldReward() {
        return goldReward;
    }

    public boolean isBoss() {
        return boss;
    }

    public boolean isAlerted() {
        return alerted;
    }

    public void setAlerted(boolean alerted) {
        this.alerted = alerted;
    }

    /**
     * Executes Zargon's AI turn for this monster without a UI observer.
     */
    public final List<String> takeTurn(DungeonBoard board, Hero hero, DiceRoller dice) {
        return takeTurn(board, hero, dice, MonsterActionObserver.NO_OP);
    }

    /**
     * Executes Zargon's AI turn for this monster, emitting step/action events to {@code observer}.
     */
    public final List<String> takeTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        Objects.requireNonNull(observer, "observer must not be null");
        if (!isAlive() || !hero.isAlive() || !alerted) {
            return List.of();
        }
        if (consumeStunTurn()) {
            return List.of(getName() + " is STUNNED and loses its turn!");
        }
        return performAiTurn(board, hero, dice, observer);
    }

    protected abstract List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer);

    /**
     * Moves up to {@code maxSteps} squares along the shortest unobstructed path toward {@code target},
     * stopping when within {@code stopDistance} Manhattan tiles. Returns the number of steps moved.
     */
    protected int moveToward(
            DungeonBoard board,
            Position target,
            int maxSteps,
            int stopDistance,
            MonsterActionObserver observer) {
        int moved = 0;
        for (int step = 0; step < maxSteps; step++) {
            if (getPosition().manhattanDistanceTo(target) <= stopDistance) {
                break;
            }
            Optional<Position> next = board.findNextStepBfs(getPosition(), target, false);
            if (next.isEmpty() || next.get().equals(target)) {
                break;
            }
            Position prev = getPosition();
            if (!board.moveMonsterOneStep(this, next.get())) {
                break;
            }
            observer.onMonsterStepped(this, prev, getPosition());
            moved++;
        }
        return moved;
    }

    /**
     * Steps up to {@code maxSteps} squares away from {@code threat} to maximize distance.
     */
    protected int retreatFrom(
            DungeonBoard board, Position threat, int maxSteps, MonsterActionObserver observer) {
        int moved = 0;
        for (int step = 0; step < maxSteps; step++) {
            int currentDist = getPosition().manhattanDistanceTo(threat);
            Optional<Position> best =
                    board.getLegalStepPositions(getPosition(), false).stream()
                            .filter(p -> !board.isTileOccupiedByCharacter(p))
                            .filter(p -> p.manhattanDistanceTo(threat) > currentDist)
                            .max(Comparator.comparingInt(p -> p.manhattanDistanceTo(threat)));
            if (best.isEmpty()) {
                break;
            }
            Position prev = getPosition();
            if (board.moveMonsterOneStep(this, best.get())) {
                observer.onMonsterStepped(this, prev, getPosition());
                moved++;
            } else {
                break;
            }
        }
        return moved;
    }

    protected List<String> tryMeleeAttack(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        if (!hero.isAlive() || getPosition().manhattanDistanceTo(hero.getPosition()) != 1) {
            return List.of();
        }
        if (!board.hasLineOfSight(getPosition(), hero.getPosition())) {
            return List.of();
        }
        try {
            CombatResult result = attackTarget(hero, board, dice);
            List<String> lines = new ArrayList<>(result.formatLogLines());
            observer.onMonsterActed(this, hero.getPosition(), lines);
            return lines;
        } catch (GameRuleException e) {
            return List.of();
        }
    }
}
