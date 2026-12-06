package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.List;

/**
 * Relentless undead phalanx whose hollow ribcage reduces ranged physical attacks by 1 Skull.
 */
public final class Skeleton extends Monster {

    public Skeleton(Position initialPosition) {
        super(initialPosition, "Skeleton", "Undead Phalanx", 1, 2, 3, 0, 5, 15, false);
        setMainHandWeapon(new ShortSword());
    }

    @Override
    public String getMapToken() {
        return "SK";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.MONSTER_UNDEAD;
    }

    @Override
    protected int adjustIncomingPhysicalSkulls(int rawSkulls, int attackDistance) {
        if (attackDistance > 1 && rawSkulls > 0) {
            return rawSkulls - 1;
        }
        return rawSkulls;
    }

    @Override
    protected List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        moveToward(board, hero.getPosition(), getMovementPoints(), 1, observer);
        return tryMeleeAttack(board, hero, dice, observer);
    }
}
