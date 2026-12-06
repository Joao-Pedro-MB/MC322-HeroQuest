package br.unicamp.mc322.heroquest.item.armor;

import br.unicamp.mc322.heroquest.item.Armor;

/**
 * Supple chainmail shirt offering reliable protection.
 */
public final class LightArmor extends Armor {

    public LightArmor() {
        super(
                "Light Armor",
                "Riveted chainmail (+1 DEF, 6 durability). Restricted from Wizards.",
                50,
                true,
                1,
                6);
    }
}
