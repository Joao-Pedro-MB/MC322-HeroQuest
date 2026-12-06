package br.unicamp.mc322.heroquest.item;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;

/**
 * Common contract for all carried, equipped, looted, or purchased items.
 */
public interface Item {

    String getName();

    String getDescription();

    int getGoldValue();

    /**
     * Polymorphically equips or consumes this item from the Hero's backpack.
     */
    String applyFromBackpack(Hero hero, DungeonBoard board, DiceRoller dice)
            throws GameRuleException;

    /**
     * Polymorphically validates and auto-equips (for gear) when purchased in the Armory.
     */
    default String onPurchased(Hero hero) throws GameRuleException {
        return "Purchased [" + getName() + "] for " + getGoldValue() + "g!";
    }

    /**
     * Validates class restrictions prior to spending gold in the Armory.
     */
    default void validatePurchaseBy(Hero hero) throws GameRuleException {
        // Consumables have no class restriction by default
    }
}
