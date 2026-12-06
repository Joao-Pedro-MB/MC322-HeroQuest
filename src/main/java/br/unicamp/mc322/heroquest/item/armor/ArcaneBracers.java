package br.unicamp.mc322.heroquest.item.armor;

import br.unicamp.mc322.heroquest.item.Armor;

/**
 * Enchanted ward bracers that grant Wizards extra defense without restricting spellcasting.
 */
public final class ArcaneBracers extends Armor {

    public ArcaneBracers() {
        super(
                "Arcane Bracers",
                "Runed leather bracers (+1 DEF, 5 durability). Usable by Wizards.",
                45,
                false,
                1,
                5);
    }
}
