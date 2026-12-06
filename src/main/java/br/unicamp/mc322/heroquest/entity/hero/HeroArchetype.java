package br.unicamp.mc322.heroquest.entity.hero;

import java.util.function.Function;

/**
 * Playable hero archetypes modeled after the classic HeroQuest classes, owning Hero instantiation.
 */
public enum HeroArchetype {
    BARBARIAN(
            "Barbarian",
            "High HP melee powerhouse; Battle Fury (+1 ATK at <=50% HP) & Whirlwind Cleave",
            Barbarian::new),
    DWARF(
            "Dwarf",
            "Armored trap master; auto-spots traps, 83% disarm + 10g salvage & Stone Skin",
            Dwarf::new),
    ELF(
            "Elf",
            "Agile spellsword; +1 movement square, Healing/Tempest magic & Starlight Volley",
            Elf::new),
    WIZARD(
            "Wizard",
            "Arcane master (6 MP); 6 elemental spells, +1 spell power & Arcane Meditate",
            Wizard::new);

    private final String displayName;
    private final String summary;
    private final Function<String, Hero> factory;

    HeroArchetype(String displayName, String summary, Function<String, Hero> factory) {
        this.displayName = displayName;
        this.summary = summary;
        this.factory = factory;
    }

    public String displayName() {
        return displayName;
    }

    public String summary() {
        return summary;
    }

    public Hero createHero(String name) {
        return factory.apply(name);
    }
}
