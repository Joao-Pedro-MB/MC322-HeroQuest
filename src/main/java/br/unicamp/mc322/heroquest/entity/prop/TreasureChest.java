package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Item;
import br.unicamp.mc322.heroquest.item.armor.ArcaneBracers;
import br.unicamp.mc322.heroquest.item.armor.LightArmor;
import br.unicamp.mc322.heroquest.item.consumable.ArcaneScroll;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.consumable.HeroicBrew;
import br.unicamp.mc322.heroquest.item.weapon.Crossbow;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Single-open dungeon treasure chest drawing rewards from the HeroQuest Treasure Deck.
 */
public final class TreasureChest extends PropEntity {

    private boolean opened;
    private boolean inspectedSafe;

    public TreasureChest(Position initialPosition) {
        super(initialPosition);
    }

    @Override
    public String getName() {
        return opened ? "Opened Chest" : "Treasure Chest";
    }

    public boolean isOpened() {
        return opened;
    }

    public void markInspectedSafe() {
        this.inspectedSafe = true;
    }

    @Override
    public String getMapToken() {
        return opened ? "cc" : "$$";
    }

    public String open(Hero hero, DiceRoller dice) throws InvalidActionException {
        if (opened) {
            throw new InvalidActionException("This treasure chest has already been looted.");
        }
        this.opened = true;
        hero.recordChestOpened();

        int goldFound = 15 + dice.nextInt(31); // 15..45g
        hero.addGold(goldFound);

        int draw = dice.nextInt(10);
        if (draw == 9 && !inspectedSafe) {
            int dmg = hero.applyDirectDamage(1);
            return "Chest opened: +"
                    + goldFound
                    + "g, but a needle trap nicked "
                    + hero.getName()
                    + " for "
                    + dmg
                    + " dmg! (Tip: Search first to disable chest traps.)";
        }

        Item loot =
                switch (draw) {
                    case 0, 1 -> new HealingPotion();
                    case 2 -> new HeroicBrew();
                    case 3 -> new ArcaneScroll();
                    case 4 -> new Dagger();
                    case 5 -> new ShortSword();
                    case 6 -> new LightArmor();
                    case 7 -> new ArcaneBracers();
                    case 8 -> new Crossbow();
                    default -> null;
                };

        if (loot == null) {
            int bonusGold = 25;
            hero.addGold(bonusGold);
            return "Chest opened: found a royal coin pouch worth " + (goldFound + bonusGold) + "g!";
        }

        try {
            hero.addItemToInventory(loot);
            return "Chest opened: found " + goldFound + "g and [" + loot.getName() + "]!";
        } catch (EquipmentRestrictionException full) {
            int sellGold = loot.getGoldValue() / 2;
            hero.addGold(sellGold);
            return "Chest opened: backpack full, converted ["
                    + loot.getName()
                    + "] into +"
                    + (goldFound + sellGold)
                    + "g total!";
        }
    }
}
