package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Heavy Orc shock trooper that gains +1 bonus Attack Die on a momentum charge (>=2 tiles moved).
 */
public final class OrcWarrior extends Monster {

    public OrcWarrior(Position initialPosition) {
        super(initialPosition, "Orc Warrior", "Orc Shock Trooper", 1, 2, 4, 2, 6, 25, false);
        setMainHandWeapon(new ShortSword());
    }

    @Override
    public String getMapToken() {
        return "OR";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.MONSTER_BRUTE;
    }

    @Override
    protected List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        List<String> logs = new ArrayList<>();
        int steps = moveToward(board, hero.getPosition(), getMovementPoints(), 1, observer);
        if (steps >= 2 && getPosition().manhattanDistanceTo(hero.getPosition()) == 1) {
            addBonusAttackDice(1);
            logs.add("Orc Warrior builds momentum for a brutal CHARGE (+1 ATK die)!");
        }
        logs.addAll(tryMeleeAttack(board, hero, dice, observer));
        return logs;
    }
}
