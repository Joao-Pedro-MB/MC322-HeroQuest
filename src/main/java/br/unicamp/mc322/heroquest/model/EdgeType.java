package br.unicamp.mc322.heroquest.model;

/**
 * Edge barrier state between two orthogonally adjacent dungeon cells.
 */
public enum EdgeType {
    OPEN,
    WALL,
    CLOSED_DOOR,
    OPEN_DOOR;

    public boolean blocksMovement(boolean canOpenDoors) {
        return switch (this) {
            case OPEN, OPEN_DOOR -> false;
            case WALL -> true;
            case CLOSED_DOOR -> !canOpenDoors;
        };
    }

    public boolean blocksVision() {
        return this == WALL || this == CLOSED_DOOR;
    }
}
