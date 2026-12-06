package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Arcane oak staff usable by Wizards with extended 2-tile reach.
 */
public final class WizardStaff extends Weapon {

    public WizardStaff() {
        super(
                "Wizard Staff",
                "Runed 2H staff (+1 ATK, reach 1-2). Usable by Wizards.",
                50,
                false,
                1,
                true,
                1,
                2,
                false);
    }
}
