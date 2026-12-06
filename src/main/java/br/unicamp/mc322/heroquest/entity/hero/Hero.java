package br.unicamp.mc322.heroquest.entity.hero;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InsufficientGoldException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.ConsumableItem;
import br.unicamp.mc322.heroquest.item.Equipment;
import br.unicamp.mc322.heroquest.item.Inventory;
import br.unicamp.mc322.heroquest.item.Item;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import br.unicamp.mc322.heroquest.model.Team;
import java.util.List;
import java.util.Objects;

/**
 * Abstract playable Hero extending {@link Character} with inventory, gold, quest telemetry,
 * and polymorphic class passives + once-per-quest active abilities.
 */
public abstract class Hero extends Character {

    private final HeroArchetype archetype;
    private final Inventory inventory = new Inventory();
    private int gold;
    private boolean classAbilityUsed;
    private int monstersSlain;
    private int chestsOpened;
    private int trapsDisarmed;

    protected Hero(
            String name,
            HeroArchetype archetype,
            int baseAttackDice,
            int baseDefenseDice,
            int maxHp,
            int mindPoints) {
        super(new Position(0, 0), name, archetype.displayName(), baseAttackDice, baseDefenseDice, maxHp, mindPoints);
        this.archetype = Objects.requireNonNull(archetype, "archetype must not be null");
    }

    @Override
    public Team getTeam() {
        return Team.HERO;
    }

    @Override
    public String getMapToken() {
        return "@H";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.HERO;
    }

    public HeroArchetype getArchetype() {
        return archetype;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getGold() {
        return gold;
    }

    public void addGold(int amount) {
        if (amount > 0) {
            this.gold += amount;
        }
    }

    public void spendGold(int amount) throws InsufficientGoldException {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0");
        }
        if (gold < amount) {
            throw new InsufficientGoldException(
                    "Need " + amount + "g, but " + getName() + " only has " + gold + "g.");
        }
        this.gold -= amount;
    }

    public boolean isClassAbilityReady() {
        return !classAbilityUsed;
    }

    protected void markClassAbilityUsed() {
        this.classAbilityUsed = true;
    }

    public int getMonstersSlain() {
        return monstersSlain;
    }

    public void recordMonsterSlain() {
        this.monstersSlain++;
    }

    public int getChestsOpened() {
        return chestsOpened;
    }

    public void recordChestOpened() {
        this.chestsOpened++;
    }

    public int getTrapsDisarmed() {
        return trapsDisarmed;
    }

    public void recordTrapDisarmed() {
        this.trapsDisarmed++;
    }

    public void prepareForNextQuest() {
        restoreFullHp();
        resetSpellbook();
        clearTurnDefenseBuff();
        this.classAbilityUsed = false;
    }

    public boolean canEquip(Equipment equipment) {
        Objects.requireNonNull(equipment, "equipment must not be null");
        return equipment.isUsableBy(archetype);
    }

    public void addItemToInventory(Item item) throws EquipmentRestrictionException {
        inventory.add(item);
    }

    public void equipWeapon(Weapon weapon) throws EquipmentRestrictionException {
        Objects.requireNonNull(weapon, "weapon must not be null");
        if (!canEquip(weapon)) {
            throw new EquipmentRestrictionException(
                    archetype.displayName() + " cannot wield " + weapon.getName() + ".");
        }
        if (!inventory.contains(weapon)) {
            inventory.add(weapon);
        }
        if (weapon.isTwoHanded()) {
            setMainHandWeapon(weapon);
            setOffHandWeapon(null);
            return;
        }
        if (getMainHand().isEmpty() || getMainHand().get().isTwoHanded()) {
            setMainHandWeapon(weapon);
            setOffHandWeapon(null);
        } else if (getMainHand().get() != weapon && getOffHand().isEmpty()) {
            setOffHandWeapon(weapon);
        } else {
            setMainHandWeapon(weapon);
        }
    }

    public void equipArmor(Armor armor) throws EquipmentRestrictionException {
        Objects.requireNonNull(armor, "armor must not be null");
        if (!canEquip(armor)) {
            throw new EquipmentRestrictionException(
                    archetype.displayName() + " cannot wear " + armor.getName() + ".");
        }
        if (!inventory.contains(armor)) {
            inventory.add(armor);
        }
        setArmorInternal(armor);
    }

    public String useConsumable(ConsumableItem item, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (!inventory.contains(item)) {
            throw new InvalidActionException(item.getName() + " is not in your backpack.");
        }
        String outcome = item.consume(this, board, dice);
        inventory.remove(item);
        return outcome;
    }

    @Override
    protected void onThrownWeaponConsumed(Weapon weapon) {
        inventory.remove(weapon);
    }

    protected void addStartingItemSilently(Item item) {
        try {
            inventory.add(item);
        } catch (EquipmentRestrictionException e) {
            throw new IllegalStateException("Starting loadout exceeded inventory capacity", e);
        }
    }

    protected void equipStartingWeaponSilently(Weapon weapon) {
        try {
            equipWeapon(weapon);
        } catch (EquipmentRestrictionException e) {
            throw new IllegalStateException("Invalid starting weapon for " + archetype, e);
        }
    }

    protected void equipStartingArmorSilently(Armor armor) {
        try {
            equipArmor(armor);
        } catch (EquipmentRestrictionException e) {
            throw new IllegalStateException("Invalid starting armor for " + archetype, e);
        }
    }

    /**
     * Movement squares added to the 2d6 movement roll (overridden by Elf).
     */
    public int getMovementBonus() {
        return 0;
    }

    /**
     * Minimum d6 roll needed to disarm a trap without a toolkit (4+ = 50% base, 2+ = 83% for Dwarf).
     */
    public int getTrapDisarmRollThreshold() {
        return 4;
    }

    /**
     * Bonus gold salvaged when disarming a trap (overridden by Dwarf).
     */
    public int getTrapSalvageGold() {
        return 0;
    }

    /**
     * Whether moving automatically reveals orthogonally adjacent hidden traps (overridden by Dwarf).
     */
    public boolean autoDetectsAdjacentTraps() {
        return false;
    }

    public abstract String getClassAbilityName();

    public abstract String getClassAbilityDescription();

    public abstract List<String> useClassAbility(DungeonBoard board, DiceRoller dice)
            throws GameRuleException;
}
