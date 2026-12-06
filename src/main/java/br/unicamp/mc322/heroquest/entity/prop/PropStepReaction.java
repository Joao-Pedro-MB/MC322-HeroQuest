package br.unicamp.mc322.heroquest.entity.prop;

import java.util.Optional;

/**
 * Immutable outcome produced when a Hero steps onto a floor {@link PropEntity}.
 */
public record PropStepReaction(boolean haltsMovement, Optional<String> message) {

    public static final PropStepReaction NONE = new PropStepReaction(false, Optional.empty());

    public static PropStepReaction note(String message) {
        return new PropStepReaction(false, Optional.of(message));
    }

    public static PropStepReaction trigger(boolean haltsMovement, String message) {
        return new PropStepReaction(haltsMovement, Optional.of(message));
    }
}
