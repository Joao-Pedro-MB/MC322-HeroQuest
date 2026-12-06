package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Non-consumable ranged crossbow firing bolts across corridors (range 2-5, cannot fire adjacent).
 */
public final class Crossbow extends Weapon {

    public Crossbow() {
        super(
                "Crossbow",
                "Precision 2H crossbow (+2 ATK, range 2-5 in LOS). Restricted from Wizards.",
                85,
                true,
                2,
                true,
                2,
                5,
                false);
    }
}
