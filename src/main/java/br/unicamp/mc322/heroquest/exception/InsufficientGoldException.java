package br.unicamp.mc322.heroquest.exception;

/**
 * Thrown when a hero tries to purchase gear or repairs in the Armory without enough gold.
 */
public class InsufficientGoldException extends GameRuleException {

    public InsufficientGoldException(String message) {
        super(message);
    }
}
