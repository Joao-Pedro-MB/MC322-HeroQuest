package br.unicamp.mc322.heroquest.model;

import java.util.Objects;

/**
 * Immutable 0-indexed board coordinate using (row, col) ordering consistently across the engine.
 */
public record Position(int row, int col) {

    public Position translate(Direction direction) {
        Objects.requireNonNull(direction, "direction must not be null");
        return new Position(row + direction.deltaRow(), col + direction.deltaCol());
    }

    public int manhattanDistanceTo(Position other) {
        Objects.requireNonNull(other, "other position must not be null");
        return Math.abs(row - other.row) + Math.abs(col - other.col);
    }

    public int chebyshevDistanceTo(Position other) {
        Objects.requireNonNull(other, "other position must not be null");
        return Math.max(Math.abs(row - other.row), Math.abs(col - other.col));
    }

    public boolean isOrthogonalTo(Position other) {
        Objects.requireNonNull(other, "other position must not be null");
        return row == other.row || col == other.col;
    }

    public String formatCoord() {
        return "(" + row + "," + col + ")";
    }
}
