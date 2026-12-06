package br.unicamp.mc322.heroquest.dice;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Production {@link DiceRoller} backed by {@link java.util.Random} with optional reproducible seed.
 */
public final class RandomDiceRoller implements DiceRoller {

    private final Random random;

    public RandomDiceRoller() {
        this.random = new Random();
    }

    public RandomDiceRoller(long seed) {
        this.random = new Random(seed);
    }

    @Override
    public List<Integer> rollMovementDice(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        List<Integer> rolls = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rolls.add(rollD6());
        }
        return List.copyOf(rolls);
    }

    @Override
    public int rollD6() {
        return random.nextInt(6) + 1;
    }

    @Override
    public CombatRoll rollCombatDice(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        List<CombatDieFace> faces = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            faces.add(CombatDieFace.fromD6(rollD6()));
        }
        return new CombatRoll(faces);
    }

    @Override
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be > 0");
        }
        return random.nextInt(bound);
    }
}
