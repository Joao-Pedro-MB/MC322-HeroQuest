package br.unicamp.mc322.heroquest.item.consumable;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.ConsumableItem;

/**
 * Restorative red potion healing 1d6 + 2 Body Points.
 */
public final class HealingPotion extends ConsumableItem {

    public HealingPotion() {
        super("Healing Potion", "Restores 1d6 + 2 HP immediately.", 25);
    }

    @Override
    public String consume(Hero hero, DungeonBoard board, DiceRoller dice) throws InvalidActionException {
        if (hero.getCurrentHp() >= hero.getMaxHp()) {
            throw new InvalidActionException(hero.getName() + " is already at full HP.");
        }
        int roll = dice.rollD6();
        int healed = hero.heal(roll + 2);
        return hero.getName()
                + " drank a Healing Potion (d6="
                + roll
                + " + 2) and restored "
                + healed
                + " HP ("
                + hero.getCurrentHp()
                + "/"
                + hero.getMaxHp()
                + ").";
    }
}
