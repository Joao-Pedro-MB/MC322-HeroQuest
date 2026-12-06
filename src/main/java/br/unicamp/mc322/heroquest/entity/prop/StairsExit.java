package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.model.Position;

/**
 * Exit staircase tile used to complete a quest once the primary quest objective is fulfilled.
 */
public final class StairsExit extends PropEntity {

    public StairsExit(Position initialPosition) {
        super(initialPosition);
    }

    @Override
    public String getName() {
        return "Exit Stairs";
    }

    @Override
    public String getMapToken() {
        return ">>";
    }
}
