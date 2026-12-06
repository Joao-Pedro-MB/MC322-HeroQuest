package br.unicamp.mc322.heroquest.spell;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Polymorphic spell contract unified for both Hero and Monster casters.
 */
public interface Spell {

    String getName();

    String getDescription();

    boolean requiresEnemyTarget();

    boolean requiresTileTarget();

    int getMaxRange();

    SpellVisualType getVisualType();

    Spell copy();

    SpellEffectResult cast(Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException;
}
