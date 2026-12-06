package br.unicamp.mc322.heroquest.entity.hero;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.armor.LightArmor;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.consumable.TrapToolkit;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import java.util.ArrayList;
import java.util.List;

/**
 * Dwarf hero: resilient armored sapper who auto-spots adjacent traps, disarms on 2+, and uses Stone Skin.
 */
public final class Dwarf extends Hero {

    public Dwarf(String name) {
        super(name, HeroArchetype.DWARF, 2, 2, 7, 3);
        equipStartingWeaponSilently(new ShortSword());
        equipStartingArmorSilently(new LightArmor());
        addStartingItemSilently(new TrapToolkit());
        addStartingItemSilently(new HealingPotion());
    }

    @Override
    public int getTrapDisarmRollThreshold() {
        return 2; // 2..6 = 83.3% success rate
    }

    @Override
    public int getTrapSalvageGold() {
        return 10;
    }

    @Override
    public boolean autoDetectsAdjacentTraps() {
        return true;
    }

    @Override
    public String getClassAbilityName() {
        return "Stone Skin";
    }

    @Override
    public String getClassAbilityDescription() {
        return "Brace for +2 Defense Dice until next turn and repair +2 durability on equipped armor.";
    }

    @Override
    public List<String> useClassAbility(DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (!isClassAbilityReady()) {
            throw new InvalidActionException("Stone Skin was already used in this quest.");
        }
        markClassAbilityUsed();
        addBonusDefenseDice(2);
        List<String> logs = new ArrayList<>();
        logs.add(getName() + " activates STONE SKIN (+2 Defense Dice until next turn)!");
        if (getEquippedArmor().isPresent()) {
            Armor armor = getEquippedArmor().get();
            armor.repair(2);
            logs.add(
                    "  Reinforced "
                            + armor.getName()
                            + " ("
                            + armor.getCurrentDurability()
                            + "/"
                            + armor.getMaxDurability()
                            + " durability).");
        }
        return logs;
    }
}
