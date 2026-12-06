package br.unicamp.mc322.heroquest.spell;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.IllegalMoveException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;

/**
 * Safely teleports the caster to any explored, unoccupied tile within Manhattan distance 6.
 */
public final class Teleport implements Spell {

    public static final int MAX_RANGE = 6;

    @Override
    public String getName() {
        return "Teleport";
    }

    @Override
    public String getDescription() {
        return "Blink to any explored, unoccupied tile within Manhattan distance 6.";
    }

    @Override
    public boolean requiresEnemyTarget() {
        return false;
    }

    @Override
    public boolean requiresTileTarget() {
        return true;
    }

    @Override
    public int getMaxRange() {
        return MAX_RANGE;
    }

    @Override
    public SpellVisualType getVisualType() {
        return SpellVisualType.TELEPORT;
    }

    @Override
    public Spell copy() {
        return new Teleport();
    }

    @Override
    public SpellEffectResult cast(
            Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (targetPos == null || !board.isInBounds(targetPos)) {
            throw new IllegalMoveException("Teleport destination is outside the dungeon bounds.");
        }
        int distance = caster.getPosition().manhattanDistanceTo(targetPos);
        if (distance < 1 || distance > MAX_RANGE) {
            throw new OutOfRangeException(
                    "Teleport destination must be within 1.." + MAX_RANGE + " tiles (got " + distance + ").");
        }
        if (board.getVisibility(targetPos) == Visibility.UNEXPLORED) {
            throw new IllegalMoveException("Cannot teleport into unexplored darkness.");
        }
        if (board.isTileOccupiedByCharacter(targetPos)) {
            throw new IllegalMoveException(
                    "Teleport destination " + targetPos.formatCoord() + " is occupied.");
        }
        Position origin = caster.getPosition();
        board.teleportCharacter(caster, targetPos);
        return SpellEffectResult.single(
                getName(),
                caster.getName()
                        + " vanished from "
                        + origin.formatCoord()
                        + " and teleported to "
                        + targetPos.formatCoord()
                        + "!");
    }
}
