package br.unicamp.mc322.heroquest.engine;

import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.Equipment;
import br.unicamp.mc322.heroquest.item.Item;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.item.armor.ArcaneBracers;
import br.unicamp.mc322.heroquest.item.armor.HeavyArmor;
import br.unicamp.mc322.heroquest.item.armor.LightArmor;
import br.unicamp.mc322.heroquest.item.armor.RoyalPlate;
import br.unicamp.mc322.heroquest.item.consumable.ArcaneScroll;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.consumable.HeroicBrew;
import br.unicamp.mc322.heroquest.item.consumable.TrapToolkit;
import br.unicamp.mc322.heroquest.item.weapon.BattleAxe;
import br.unicamp.mc322.heroquest.item.weapon.Broadsword;
import br.unicamp.mc322.heroquest.item.weapon.Crossbow;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import br.unicamp.mc322.heroquest.item.weapon.WizardStaff;
import java.util.List;
import java.util.function.Supplier;

/**
 * The King's Armory between Campaign Quests where heroes spend looted gold on gear, consumables,
 * and armor repairs.
 */
public final class ArmoryShop {

    public static final int ARMOR_REPAIR_COST = 15;

    public record CatalogEntry(String label, int price, String summary, Supplier<Item> factory) {}

    private final List<CatalogEntry> catalog =
            List.of(
                    entry(new HealingPotion(), HealingPotion::new),
                    entry(new HeroicBrew(), HeroicBrew::new),
                    entry(new ArcaneScroll(), ArcaneScroll::new),
                    entry(new TrapToolkit(), TrapToolkit::new),
                    entry(new Dagger(), Dagger::new),
                    entry(new ShortSword(), ShortSword::new),
                    entry(new Broadsword(), Broadsword::new),
                    entry(new BattleAxe(), BattleAxe::new),
                    entry(new Crossbow(), Crossbow::new),
                    entry(new WizardStaff(), WizardStaff::new),
                    entry(new ArcaneBracers(), ArcaneBracers::new),
                    entry(new LightArmor(), LightArmor::new),
                    entry(new HeavyArmor(), HeavyArmor::new),
                    entry(new RoyalPlate(), RoyalPlate::new));

    private static CatalogEntry entry(Item sample, Supplier<Item> factory) {
        return new CatalogEntry(
                sample.getName(), sample.getGoldValue(), sample.getDescription(), factory);
    }

    public List<CatalogEntry> getCatalog() {
        return catalog;
    }

    public String purchaseItem(Hero hero, int catalogIndex) throws GameRuleException {
        if (catalogIndex < 0 || catalogIndex >= catalog.size()) {
            throw new InvalidActionException("Invalid Armory catalog selection.");
        }
        CatalogEntry selected = catalog.get(catalogIndex);
        Item item = selected.factory().get();
        if (item instanceof Equipment equipment && !hero.canEquip(equipment)) {
            throw new br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException(
                    hero.getArchetypeTitle() + " cannot use " + equipment.getName() + ".");
        }
        if (hero.getInventory().isFull()) {
            throw new br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException(
                    "Backpack is full! Use or drop an item first.");
        }
        hero.spendGold(selected.price());
        hero.addItemToInventory(item);
        if (item instanceof Weapon weapon) {
            hero.equipWeapon(weapon);
            return "Purchased and equipped [" + weapon.getName() + "] for " + selected.price() + "g!";
        }
        if (item instanceof Armor armor) {
            hero.equipArmor(armor);
            return "Purchased and equipped [" + armor.getName() + "] for " + selected.price() + "g!";
        }
        return "Purchased [" + item.getName() + "] for " + selected.price() + "g!";
    }

    public String repairEquippedArmor(Hero hero) throws GameRuleException {
        Armor armor =
                hero.getEquippedArmor()
                        .orElseThrow(
                                () -> new InvalidActionException("You have no armor equipped to repair."));
        if (armor.getCurrentDurability() >= armor.getMaxDurability()) {
            throw new InvalidActionException(armor.getName() + " is already at full durability.");
        }
        hero.spendGold(ARMOR_REPAIR_COST);
        armor.repairFull();
        return "Blacksmith restored "
                + armor.getName()
                + " to full durability ("
                + armor.getMaxDurability()
                + "/"
                + armor.getMaxDurability()
                + ") for "
                + ARMOR_REPAIR_COST
                + "g.";
    }
}
