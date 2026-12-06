package br.unicamp.mc322.heroquest.dice;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Immutable result of rolling one or more HeroQuest combat dice.
 */
public record CombatRoll(List<CombatDieFace> faces) {

    public CombatRoll {
        faces = List.copyOf(faces);
    }

    public int skulls() {
        return (int) faces.stream().filter(f -> f == CombatDieFace.SKULL).count();
    }

    public int whiteShields() {
        return (int) faces.stream().filter(f -> f == CombatDieFace.WHITE_SHIELD).count();
    }

    public int blackShields() {
        return (int) faces.stream().filter(f -> f == CombatDieFace.BLACK_SHIELD).count();
    }

    public String formatFaces() {
        if (faces.isEmpty()) {
            return "(no dice)";
        }
        return faces.stream().map(CombatDieFace::label).collect(Collectors.joining(" "));
    }
}
