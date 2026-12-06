package br.unicamp.mc322.heroquest.item.armor;

import br.unicamp.mc322.heroquest.item.Armor;

/**
 * Forged steel cuirass and greaves providing strong frontline defense.
 */
public final class HeavyArmor extends Armor {

    public HeavyArmor() {
        super(
                "Heavy Armor",
                "Steel half-plate (+2 DEF, 8 durability). Restricted from Wizards.",
                95,
                true,
                2,
                8);
    }
}
