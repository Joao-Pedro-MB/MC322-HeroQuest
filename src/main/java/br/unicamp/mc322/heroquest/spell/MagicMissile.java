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
 * Unerring bolt of pure arcane energy (range 5 LOS, 3 damage, +1 at 6+ Mind Points).
 */
public final class MagicMissile implements Spell {

    private static final int MAX_RANGE = 5;
    private static final int BASE_DAMAGE = 3;

    @Override
    public String getName() {
        return "Magic Missile";
    }

    @Override
    public String getDescription() {
        return "Range 5 LOS: 3 unerring arcane dmg (+1 at 6+ MP). Cannot be blocked by armor.";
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
        return SpellVisualType.ARCANE_BOLT;
    }

    @Override
    public Spell copy() {
        return new MagicMissile();
    }

    @Override
    public SpellEffectResult cast(
            Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (targetPos == null) {
            throw new OutOfRangeException("Magic Missile requires a target position.");
        }
        int distance = caster.getPosition().manhattanDistanceTo(targetPos);
        if (distance < 1 || distance > MAX_RANGE) {
            throw new OutOfRangeException(
                    "Target is out of Magic Missile range (" + distance + " > " + MAX_RANGE + ").");
        }
        if (!board.hasLineOfSight(caster.getPosition(), targetPos)) {
            throw new OutOfRangeException("No line of sight to target for Magic Missile.");
        }
        Character target =
                board.getCharacterAt(targetPos)
                        .filter(c -> c.isAlive() && c.getTeam() != caster.getTeam())
                        .orElseThrow(
                                () ->
                                        new OutOfRangeException(
                                                "No valid enemy target at " + targetPos.formatCoord() + "."));

        int damage = BASE_DAMAGE + (caster.getMindPoints() >= 6 ? 1 : 0);
        target.applyDirectDamage(damage);
        List<String> logs = new ArrayList<>();
        logs.add(
                caster.getName()
                        + " fired Magic Missile at "
                        + target.getName()
                        + " for "
                        + damage
                        + " unerring dmg ("
                        + target.getCurrentHp()
                        + "/"
                        + target.getMaxHp()
                        + " HP).");
        if (!target.isAlive()) {
            logs.add(board.handleCharacterDefeat(target, caster));
        }
        return new SpellEffectResult(getName(), logs);
    }
}
