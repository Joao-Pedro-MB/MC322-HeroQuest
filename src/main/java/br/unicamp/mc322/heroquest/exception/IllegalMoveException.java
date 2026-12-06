package br.unicamp.mc322.heroquest.exception;

/**
 * Thrown when a character attempts to move out of bounds, into a wall, or into an occupied tile.
 */
public class IllegalMoveException extends GameRuleException {

    public IllegalMoveException(String message) {
        super(message);
    }
}
