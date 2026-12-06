package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Heavy two-handed warrior sword delivering strong melee strikes.
 */
public final class Broadsword extends Weapon {

    public Broadsword() {
        super(
                "Broadsword",
                "Heavy 2H greatsword (+3 ATK, melee). Cannot be wielded by a Wizard.",
                75,
                true,
                3,
                true,
                1,
                1,
                false);
    }
}
