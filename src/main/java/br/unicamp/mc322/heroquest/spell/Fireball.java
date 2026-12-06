package br.unicamp.mc322.heroquest.spell;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.CombatRoll;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Team;
import java.util.ArrayList;
import java.util.List;

/**
 * Explosive flame spell dealing primary arcane damage (resistible via Mind Points) plus orthogonal splash.
 */
public final class Fireball implements Spell {

    private static final int MAX_RANGE = 5;
    private static final int BASE_PRIMARY_DAMAGE = 4;
    private static final int SPLASH_DAMAGE = 2;

    @Override
    public String getName() {
        return "Fireball";
    }

    @Override
    public String getDescription() {
        return "Range 5 LOS: 4 dmg (+1 at 6+ MP) to target + 2 splash dmg to adjacent enemies.";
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
        return SpellVisualType.FIREBALL;
    }

    @Override
    public Spell copy() {
        return new Fireball();
    }

    @Override
    public SpellEffectResult cast(
            Character caster, Position targetPos, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (targetPos == null) {
            throw new OutOfRangeException("Fireball requires a target position.");
        }
        int distance = caster.getPosition().manhattanDistanceTo(targetPos);
        if (distance < 1 || distance > MAX_RANGE) {
            throw new OutOfRangeException(
                    "Target is out of Fireball range (" + distance + " > " + MAX_RANGE + ").");
        }
        if (!board.hasLineOfSight(caster.getPosition(), targetPos)) {
            throw new OutOfRangeException("No line of sight to target for Fireball.");
        }
        Character target =
                board.getCharacterAt(targetPos)
                        .filter(c -> c.isAlive() && c.getTeam() != caster.getTeam())
                        .orElseThrow(
                                () ->
                                        new OutOfRangeException(
                                                "No valid enemy target at " + targetPos.formatCoord() + "."));

        List<String> logs = new ArrayList<>();
        int rawDamage = BASE_PRIMARY_DAMAGE + (caster.getMindPoints() >= 6 ? 1 : 0);
        int resistDice = Math.max(0, target.getMindPoints() / 3);
        int resisted = 0;
        String resistDetail = "";
        if (resistDice > 0) {
            CombatRoll roll = dice.rollCombatDice(resistDice);
            resisted = target.getTeam() == Team.HERO ? roll.whiteShields() : roll.blackShields();
            resistDetail = " (Mind resist " + roll.formatFaces() + " blocked " + resisted + ")";
        }

        int finalDamage = Math.max(0, rawDamage - resisted);
        target.applyDirectDamage(finalDamage);
        String primaryLine =
                caster.getName()
                        + " hurled Fireball at "
                        + target.getName()
                        + " for "
                        + finalDamage
                        + " dmg"
                        + resistDetail
                        + " ("
                        + target.getCurrentHp()
                        + "/"
                        + target.getMaxHp()
                        + " HP).";
        logs.add(primaryLine);
        if (!target.isAlive()) {
            logs.add(board.handleCharacterDefeat(target, caster));
        }

        for (Character neighbor : board.getOrthogonalCharacters(targetPos)) {
            if (neighbor.isAlive() && neighbor.getTeam() != caster.getTeam()) {
                neighbor.applyDirectDamage(SPLASH_DAMAGE);
                logs.add(
                        "  Fireball splash scorches "
                                + neighbor.getName()
                                + " for "
                                + SPLASH_DAMAGE
                                + " dmg ("
                                + neighbor.getCurrentHp()
                                + "/"
                                + neighbor.getMaxHp()
                                + " HP).");
                if (!neighbor.isAlive()) {
                    logs.add("  " + board.handleCharacterDefeat(neighbor, caster));
                }
            }
        }
        return new SpellEffectResult(getName(), logs);
    }
}
