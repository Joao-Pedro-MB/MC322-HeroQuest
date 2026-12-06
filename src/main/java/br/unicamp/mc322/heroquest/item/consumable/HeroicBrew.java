package br.unicamp.mc322.heroquest.item.consumable;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.item.ConsumableItem;

/**
 * Alchemical tonic empowering the Hero's next attack with +2 bonus Combat Dice.
 */
public final class HeroicBrew extends ConsumableItem {

    public HeroicBrew() {
        super("Heroic Brew", "Grants +2 bonus Attack Dice on your next attack.", 35);
    }

    @Override
    public String consume(Hero hero, DungeonBoard board, DiceRoller dice) {
        hero.addBonusAttackDice(2);
        return hero.getName() + " drank Heroic Brew! Next attack gains +2 Attack Dice.";
    }
}
