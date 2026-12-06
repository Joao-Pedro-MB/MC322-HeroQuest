package br.unicamp.mc322.heroquest.spell;

/**
 * Semantic visual effect category exposed polymorphically by every {@link Spell},
 * eliminating {@code instanceof} chains in {@code GameEngine} and {@code DemoAgent}.
 */
public enum SpellVisualType {
    FIREBALL,
    FROST_BOLT,
    ARCANE_BOLT,
    TELEPORT,
    SELF_LIGHT
}
