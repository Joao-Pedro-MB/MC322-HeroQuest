package br.unicamp.mc322.heroquest.exception;

/**
 * Base checked exception for all domain rule violations in HeroQuest.
 * Caught at the turn/command boundary to provide clear player feedback without losing turns.
 */
public class GameRuleException extends Exception {

    public GameRuleException(String message) {
        super(message);
    }
}
