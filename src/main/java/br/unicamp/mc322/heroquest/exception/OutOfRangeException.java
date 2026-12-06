package br.unicamp.mc322.heroquest.exception;

/**
 * Thrown when an attack, spell, or teleport target is out of range or blocked by line of sight.
 */
public class OutOfRangeException extends GameRuleException {

    public OutOfRangeException(String message) {
        super(message);
    }
}
