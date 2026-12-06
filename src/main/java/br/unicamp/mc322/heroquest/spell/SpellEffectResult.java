package br.unicamp.mc322.heroquest.spell;

import java.util.List;

/**
 * Immutable summary returned after casting any spell.
 */
public record SpellEffectResult(String spellName, List<String> logLines) {

    public SpellEffectResult {
        logLines = List.copyOf(logLines);
    }

    public static SpellEffectResult single(String spellName, String line) {
        return new SpellEffectResult(spellName, List.of(line));
    }
}
