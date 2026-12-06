package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.item.weapon.WizardStaff;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import java.util.ArrayList;
import java.util.List;

/**
 * Undead spellcaster that casts Magic Missile from range 2-5 in LOS and kites away from melee.
 * Fixes the legacy 2020 bug where EsqueletoMago never cast any of its prepared spells.
 */
public final class SkeletonMage extends Monster {

    public SkeletonMage(Position initialPosition) {
        super(initialPosition, "Skeleton Mage", "Undead Caster", 1, 2, 3, 4, 5, 25, false);
        setMainHandWeapon(new WizardStaff());
        registerStartingSpell(new MagicMissile());
        registerStartingSpell(new MagicMissile());
    }

    @Override
    public String getMapToken() {
        return "EM";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.MONSTER_CASTER;
    }

    @Override
    protected List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        List<String> logs = new ArrayList<>();
        if (canCastSpells()) {
            int dist = getPosition().manhattanDistanceTo(hero.getPosition());
            if (dist == 1) {
                retreatFrom(board, hero.getPosition(), 2, observer);
                dist = getPosition().manhattanDistanceTo(hero.getPosition());
            } else if (dist > 5 || !board.hasLineOfSight(getPosition(), hero.getPosition())) {
                moveToward(board, hero.getPosition(), getMovementPoints(), 3, observer);
                dist = getPosition().manhattanDistanceTo(hero.getPosition());
            }

            if (dist >= 1 && dist <= 5 && board.hasLineOfSight(getPosition(), hero.getPosition())) {
                try {
                    SpellEffectResult res = castSpell(0, hero.getPosition(), board, dice);
                    logs.addAll(res.logLines());
                    observer.onMonsterActed(this, hero.getPosition(), res.logLines());
                    return logs;
                } catch (GameRuleException ignored) {
                    // Fall back to melee if spell targeting fails
                }
            }
            return logs;
        }

        moveToward(board, hero.getPosition(), getMovementPoints(), 1, observer);
        logs.addAll(tryMeleeAttack(board, hero, dice, observer));
        return logs;
    }
}
