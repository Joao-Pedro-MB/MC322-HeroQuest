package br.unicamp.mc322.heroquest.entity.hero;

/**
 * Playable hero archetypes modeled after the classic HeroQuest classes.
 */
public enum HeroArchetype {
    BARBARIAN("Barbarian", "High HP melee powerhouse; Battle Fury (+1 ATK at <=50% HP) & Whirlwind Cleave"),
    DWARF("Dwarf", "Armored trap master; auto-spots traps, 83% disarm + 10g salvage & Stone Skin"),
    ELF("Elf", "Agile spellsword; +1 movement square, Healing/Tempest magic & Starlight Volley"),
    WIZARD("Wizard", "Arcane master (6 MP); 6 elemental spells, +1 spell power & Arcane Meditate");

    private final String displayName;
    private final String summary;

    HeroArchetype(String displayName, String summary) {
        this.displayName = displayName;
        this.summary = summary;
    }

    public String displayName() {
        return displayName;
    }

    public String summary() {
        return summary;
    }
}
