package br.unicamp.mc322.heroquest.model;

/**
 * Semantic rendering category exposed polymorphically by every {@code BoardEntity},
 * eliminating {@code instanceof} chains inside the CLI renderer.
 */
public enum RenderStyle {
    HERO,
    MONSTER_SKIRMISHER,
    MONSTER_UNDEAD,
    MONSTER_CASTER,
    MONSTER_BRUTE,
    MONSTER_BOSS,
    CHEST_CLOSED,
    PROP_DEPLETED,
    TRAP_ACTIVE,
    SHRINE_ACTIVE,
    EXIT_STAIRS
}
