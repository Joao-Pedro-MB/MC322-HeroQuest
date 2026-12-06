package br.unicamp.mc322.heroquest.entity.prop;

/**
 * Varieties of hidden HeroQuest dungeon traps.
 */
public enum TrapType {
    PIT("Pit Trap", 2, true),
    SPEAR("Spear Trap", 3, false),
    POISON_DART("Poison Dart Trap", 2, false);

    private final String displayName;
    private final int damage;
    private final boolean endsMovement;

    TrapType(String displayName, int damage, boolean endsMovement) {
        this.displayName = displayName;
        this.damage = damage;
        this.endsMovement = endsMovement;
    }

    public String displayName() {
        return displayName;
    }

    public int damage() {
        return damage;
    }

    public boolean endsMovement() {
        return endsMovement;
    }
}
