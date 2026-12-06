package br.unicamp.mc322.heroquest.item.armor;

import br.unicamp.mc322.heroquest.item.Armor;

/**
 * Masterwork royal plate armor from the King's Armory.
 */
public final class RoyalPlate extends Armor {

    public RoyalPlate() {
        super(
                "Royal Plate",
                "Masterwork knight plate (+3 DEF, 10 durability). Restricted from Wizards.",
                150,
                true,
                3,
                10);
    }
}
