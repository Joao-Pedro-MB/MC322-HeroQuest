package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Light one-handed blade usable in melee without loss, or thrown up to 4 tiles (consumed on throw).
 */
public final class Dagger extends Weapon {

    public Dagger() {
        super(
                "Dagger",
                "Light 1H blade (+1 ATK). Reusable in melee; consumed if thrown at range 2-4.",
                20,
                false,
                1,
                false,
                1,
                4,
                true);
    }
}
