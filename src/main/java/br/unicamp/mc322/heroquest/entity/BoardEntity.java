package br.unicamp.mc322.heroquest.entity;

import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.Objects;

/**
 * Abstract root of every entity placed on the HeroQuest dungeon board.
 * Enforces strict encapsulation of board coordinates and map rendering tokens.
 */
public abstract class BoardEntity {

    private Position position;

    protected BoardEntity(Position initialPosition) {
        this.position = Objects.requireNonNull(initialPosition, "initialPosition must not be null");
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position newPosition) {
        this.position = Objects.requireNonNull(newPosition, "newPosition must not be null");
    }

    public abstract String getName();

    /**
     * Strictly 2 single-width ASCII characters rendered inside the 79-column CLI board grid.
     */
    public abstract String getMapToken();

    public abstract RenderStyle getRenderStyle();

    public abstract boolean blocksMovement();

    public abstract boolean blocksVision();
}
