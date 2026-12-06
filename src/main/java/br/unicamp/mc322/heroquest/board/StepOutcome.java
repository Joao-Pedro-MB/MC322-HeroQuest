package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.model.Position;
import java.util.List;

/**
 * Structured outcome of a single hero movement step on {@link DungeonBoard}.
 */
public record StepOutcome(
        Position newPosition,
        boolean openedDoor,
        boolean haltedMovement,
        List<String> events) {

    public StepOutcome {
        events = List.copyOf(events);
    }
}
