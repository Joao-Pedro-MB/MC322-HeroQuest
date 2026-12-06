package br.unicamp.mc322.heroquest.item.weapon;

import br.unicamp.mc322.heroquest.item.Weapon;

/**
 * Top-tier two-handed martial axe sold in the Armory or hidden in rare dungeon vaults.
 */
public final class BattleAxe extends Weapon {

    public BattleAxe() {
        super(
                "Battle Axe",
                "Devastating 2H double-headed axe (+4 ATK, melee). Restricted from Wizards.",
                120,
                true,
                4,
                true,
                1,
                1,
                false);
    }
}
