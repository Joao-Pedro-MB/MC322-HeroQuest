package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Reliable one-handed melee blade that pairs cleanly with a second one-handed weapon.
 */
public final class ShortSword extends Weapon {

    public ShortSword() {
        super(
                "Short Sword",
                "Balanced 1H steel sword (+2 ATK, melee).",
                40,
                true,
                2,
                false,
                1,
                1,
                false);
    }
}
