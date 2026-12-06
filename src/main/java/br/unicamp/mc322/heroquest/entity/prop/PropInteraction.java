package br.unicamp.mc322.heroquest.entity.prop;

/**
 * Immutable outcome produced when a Hero actively interacts ([F]) with a {@link PropEntity}.
 */
public record PropInteraction(boolean completesQuest, String message) {}
