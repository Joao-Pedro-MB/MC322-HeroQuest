package br.unicamp.mc322.heroquest.exception;

/**
 * Thrown when a player attempts an unavailable action (spent action, already-opened chest, etc.).
 */
public class InvalidActionException extends GameRuleException {

    public InvalidActionException(String message) {
        super(message);
    }
}
