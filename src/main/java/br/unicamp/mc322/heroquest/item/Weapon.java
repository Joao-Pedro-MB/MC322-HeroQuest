package br.unicamp.mc322.heroquest.item;

/**
 * Abstract weapon hierarchy encapsulating attack bonuses, handedness, range, and throw semantics.
 */
public abstract class Weapon extends Equipment {

    private final int attackBonus;
    private final boolean twoHanded;
    private final int minRange;
    private final int maxRange;
    private final boolean consumableWhenThrown;

    protected Weapon(
            String name,
            String description,
            int goldValue,
            boolean wizardRestricted,
            int attackBonus,
            boolean twoHanded,
            int minRange,
            int maxRange,
            boolean consumableWhenThrown) {
        super(name, description, goldValue, wizardRestricted);
        if (attackBonus < 0) {
            throw new IllegalArgumentException("attackBonus must be >= 0");
        }
        if (minRange < 1 || maxRange < minRange) {
            throw new IllegalArgumentException("Invalid weapon range: " + minRange + ".." + maxRange);
        }
        this.attackBonus = attackBonus;
        this.twoHanded = twoHanded;
        this.minRange = minRange;
        this.maxRange = maxRange;
        this.consumableWhenThrown = consumableWhenThrown;
    }

    public int getAttackBonus() {
        return attackBonus;
    }

    public boolean isTwoHanded() {
        return twoHanded;
    }

    public int getMinRange() {
        return minRange;
    }

    public int getMaxRange() {
        return maxRange;
    }

    public boolean isRanged() {
        return maxRange > 1;
    }

    public boolean isConsumableWhenThrown() {
        return consumableWhenThrown;
    }

    public boolean canAttackAtDistance(int distance) {
        return distance >= minRange && distance <= maxRange;
    }

    public String formatStats() {
        String hands = twoHanded ? "2H" : "1H";
        String range = minRange == maxRange ? "rng " + minRange : "rng " + minRange + "-" + maxRange;
        String thrown = consumableWhenThrown ? ", throwable" : "";
        return "+" + attackBonus + " ATK (" + hands + ", " + range + thrown + ")";
    }
}
