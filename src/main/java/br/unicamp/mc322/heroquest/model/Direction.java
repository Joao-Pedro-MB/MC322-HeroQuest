package br.unicamp.mc322.heroquest.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Cardinal movement and edge directions on the dungeon grid.
 */
public enum Direction {
    NORTH(-1, 0, 'W'),
    SOUTH(1, 0, 'S'),
    WEST(0, -1, 'A'),
    EAST(0, 1, 'D');

    private final int deltaRow;
    private final int deltaCol;
    private final char keyHint;

    Direction(int deltaRow, int deltaCol, char keyHint) {
        this.deltaRow = deltaRow;
        this.deltaCol = deltaCol;
        this.keyHint = keyHint;
    }

    public int deltaRow() {
        return deltaRow;
    }

    public int deltaCol() {
        return deltaCol;
    }

    public char keyHint() {
        return keyHint;
    }

    public Direction opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    public static Optional<Direction> fromInput(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        return switch (rawToken.trim().toUpperCase(Locale.ROOT)) {
            case "W", "N", "UP", "NORTH" -> Optional.of(NORTH);
            case "S", "DOWN", "SOUTH" -> Optional.of(SOUTH);
            case "A", "WEST", "LEFT" -> Optional.of(WEST);
            case "D", "E", "EAST", "RIGHT" -> Optional.of(EAST);
            default -> Optional.empty();
        };
    }

    /**
     * Returns the cardinal direction from {@code from} to an orthogonally adjacent {@code to} tile.
     */
    public static Optional<Direction> between(Position from, Position to) {
        if (from == null || to == null) {
            return Optional.empty();
        }
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        for (Direction d : values()) {
            if (d.deltaRow == dr && d.deltaCol == dc) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }
}
