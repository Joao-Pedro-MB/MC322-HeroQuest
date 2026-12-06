package br.unicamp.mc322.heroquest.dice;

/**
 * Faces of the authentic 6-sided HeroQuest combat die:
 * 3 Skulls (50%), 2 White Hero Shields (33.3%), and 1 Black Monster Shield (16.7%).
 */
public enum CombatDieFace {
    SKULL("[SKULL]"),
    WHITE_SHIELD("[H-SHIELD]"),
    BLACK_SHIELD("[M-SHIELD]");

    private final String label;

    CombatDieFace(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * Maps a 1..6 d6 outcome onto the authentic HeroQuest combat die face.
     */
    public static CombatDieFace fromD6(int pip) {
        if (pip < 1 || pip > 6) {
            throw new IllegalArgumentException("Combat die pip must be in [1, 6], got: " + pip);
        }
        if (pip <= 3) {
            return SKULL;
        }
        if (pip <= 5) {
            return WHITE_SHIELD;
        }
        return BLACK_SHIELD;
    }
}
