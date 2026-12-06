package br.unicamp.mc322.heroquest;

import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.dice.CombatRoll;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

/**
 * Deterministic {@link DiceRoller} test double for repeatable JUnit 5 tests.
 */
public final class FixedDiceRoller implements DiceRoller {

    private final Queue<Integer> d6Queue = new ArrayDeque<>();
    private final Queue<CombatDieFace> combatQueue = new ArrayDeque<>();
    private final Queue<Integer> intQueue = new ArrayDeque<>();
    private int defaultD6 = 4;
    private CombatDieFace defaultFace = CombatDieFace.SKULL;
    private int defaultInt = 0;

    public FixedDiceRoller withD6(int... values) {
        for (int v : values) {
            d6Queue.add(v);
        }
        return this;
    }

    public FixedDiceRoller withCombatFaces(CombatDieFace... faces) {
        combatQueue.addAll(Arrays.asList(faces));
        return this;
    }

    public FixedDiceRoller withNextInts(int... values) {
        for (int v : values) {
            intQueue.add(v);
        }
        return this;
    }

    public FixedDiceRoller defaultD6(int value) {
        this.defaultD6 = value;
        return this;
    }

    public FixedDiceRoller defaultFace(CombatDieFace face) {
        this.defaultFace = face;
        return this;
    }

    public FixedDiceRoller defaultInt(int value) {
        this.defaultInt = value;
        return this;
    }

    @Override
    public List<Integer> rollMovementDice(int count) {
        List<Integer> rolls = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rolls.add(rollD6());
        }
        return List.copyOf(rolls);
    }

    @Override
    public int rollD6() {
        return d6Queue.isEmpty() ? defaultD6 : d6Queue.poll();
    }

    @Override
    public CombatRoll rollCombatDice(int count) {
        List<CombatDieFace> faces = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            faces.add(combatQueue.isEmpty() ? defaultFace : combatQueue.poll());
        }
        return new CombatRoll(faces);
    }

    @Override
    public int nextInt(int bound) {
        int val = intQueue.isEmpty() ? defaultInt : intQueue.poll();
        return Math.floorMod(val, bound);
    }
}
