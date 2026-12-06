package br.unicamp.mc322.heroquest.item;

/**
 * Abstract armor hierarchy with properly encapsulated integer durability and defense bonuses.
 */
public abstract class Armor extends Equipment {

    private final int defenseBonus;
    private final int maxDurability;
    private int currentDurability;

    protected Armor(
            String name,
            String description,
            int goldValue,
            boolean wizardRestricted,
            int defenseBonus,
            int maxDurability) {
        super(name, description, goldValue, wizardRestricted);
        if (defenseBonus < 0 || maxDurability <= 0) {
            throw new IllegalArgumentException("Armor bonus must be >= 0 and maxDurability > 0");
        }
        this.defenseBonus = defenseBonus;
        this.maxDurability = maxDurability;
        this.currentDurability = maxDurability;
    }

    public int getDefenseBonus() {
        return isBroken() ? 0 : defenseBonus;
    }

    public int getNominalDefenseBonus() {
        return defenseBonus;
    }

    public int getMaxDurability() {
        return maxDurability;
    }

    public int getCurrentDurability() {
        return currentDurability;
    }

    public boolean isBroken() {
        return currentDurability <= 0;
    }

    public void degrade(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("degrade amount must be >= 0");
        }
        currentDurability = Math.max(0, currentDurability - amount);
    }

    public void repair(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("repair amount must be >= 0");
        }
        currentDurability = Math.min(maxDurability, currentDurability + amount);
    }

    public void repairFull() {
        currentDurability = maxDurability;
    }

    public String formatStats() {
        String status = isBroken() ? "BROKEN" : currentDurability + "/" + maxDurability + " dur";
        return "+" + getDefenseBonus() + " DEF (" + status + ")";
    }
}
