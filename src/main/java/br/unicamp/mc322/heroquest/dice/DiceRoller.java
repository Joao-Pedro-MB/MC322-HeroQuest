package br.unicamp.mc322.heroquest.dice;

import java.util.List;

/**
 * Seam for all stochastic game mechanics (movement dice, combat dice, loot & procedural generation).
 * Injecting this interface keeps all game rules deterministic and unit-testable.
 */
public interface DiceRoller {

    /**
     * Rolls {@code count} standard 6-sided movement dice, returning each die value in [1, 6].
     */
    List<Integer> rollMovementDice(int count);

    /**
     * Rolls a single standard 6-sided die in [1, 6].
     */
    int rollD6();

    /**
     * Rolls {@code count} HeroQuest combat dice.
     */
    CombatRoll rollCombatDice(int count);

    /**
     * Returns an integer in [0, bound).
     */
    int nextInt(int bound);
}
