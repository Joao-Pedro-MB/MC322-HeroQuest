package br.unicamp.mc322.heroquest.spell;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.model.Position;
import java.util.ArrayList;
import java.util.List;

/**
 * Gale-force wind spell dealing 2 arcane damage and stunning the target for 1 turn.
 */
public final class Tempest implements Spell {

    private static final int MAX_RANGE = 5;
    private static final int DAMAGE = 2;

    @Override
    public String getName() {
        return "Tempest";
    }

    @Override
    public String getDescription() {
        return "Range 5 LOS: deals 2 arcane dmg and stuns target for 1 turn.";
    }

    @Override
    public boolean requiresEnemyTarget() {
        return true;
    }

    @Override
    public boolean requiresTileTarget() {
        return false;
    }

    @Override
    public int getMaxRange() {
        return MAX_RANGE;
    }

    @Override
    public SpellVisualType getVisualType() {
        return SpellVisualType.FROST_BOLT;
    }

    @Override
    public Spell copy() {
        return new Tempest();
    }

    @Override
    public SpellEffectResult cast(
            Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (targetPos == null) {
            throw new OutOfRangeException("Tempest requires a target position.");
        }
        int distance = caster.getPosition().manhattanDistanceTo(targetPos);
        if (distance < 1 || distance > MAX_RANGE) {
            throw new OutOfRangeException(
                    "Target is out of Tempest range (" + distance + " > " + MAX_RANGE + ").");
        }
        if (!board.hasLineOfSight(caster.getPosition(), targetPos)) {
            throw new OutOfRangeException("No line of sight to target for Tempest.");
        }
        Character target =
                board.getCharacterAt(targetPos)
                        .filter(c -> c.isAlive() && c.getTeam() != caster.getTeam())
                        .orElseThrow(
                                () ->
                                        new OutOfRangeException(
                                                "No valid enemy target at " + targetPos.formatCoord() + "."));

        target.applyDirectDamage(DAMAGE);
        List<String> logs = new ArrayList<>();
        if (target.isAlive()) {
            target.applyStun(1);
            logs.add(
                    caster.getName()
                            + " conjured Tempest on "
                            + target.getName()
                            + " for "
                            + DAMAGE
                            + " dmg and STUNNED them for 1 turn ("
                            + target.getCurrentHp()
                            + "/"
                            + target.getMaxHp()
                            + " HP)!");
        } else {
            logs.add(
                    caster.getName()
                            + " conjured Tempest on "
                            + target.getName()
                            + " for "
                            + DAMAGE
                            + " dmg (0/"
                            + target.getMaxHp()
                            + " HP).");
            logs.add(board.handleCharacterDefeat(target, caster));
        }
        return new SpellEffectResult(getName(), logs);
    }
}
