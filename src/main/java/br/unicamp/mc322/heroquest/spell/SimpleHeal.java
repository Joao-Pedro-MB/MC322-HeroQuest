package br.unicamp.mc322.heroquest.spell;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Restorative spell healing 1d6 + (Mind Points / 2) HP on the caster.
 */
public final class SimpleHeal implements Spell {

    @Override
    public String getName() {
        return "Simple Heal";
    }

    @Override
    public String getDescription() {
        return "Self-cast: restores 1d6 + (MP / 2) HP.";
    }

    @Override
    public boolean requiresEnemyTarget() {
        return false;
    }

    @Override
    public boolean requiresTileTarget() {
        return false;
    }

    @Override
    public int getMaxRange() {
        return 0;
    }

    @Override
    public SpellVisualType getVisualType() {
        return SpellVisualType.SELF_LIGHT;
    }

    @Override
    public Spell copy() {
        return new SimpleHeal();
    }

    @Override
    public SpellEffectResult cast(
            Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws InvalidActionException {
        if (caster.getCurrentHp() >= caster.getMaxHp()) {
            throw new InvalidActionException(caster.getName() + " is already at full HP.");
        }
        int roll = dice.rollD6();
        int mindBonus = caster.getMindPoints() / 2;
        int healed = caster.heal(roll + mindBonus);
        return SpellEffectResult.single(
                getName(),
                caster.getName()
                        + " cast Simple Heal (d6="
                        + roll
                        + " + "
                        + mindBonus
                        + " MP bonus) and restored "
                        + healed
                        + " HP ("
                        + caster.getCurrentHp()
                        + "/"
                        + caster.getMaxHp()
                        + ").");
    }
}
