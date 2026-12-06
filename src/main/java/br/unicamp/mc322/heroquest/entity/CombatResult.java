package br.unicamp.mc322.heroquest.entity;

import br.unicamp.mc322.heroquest.dice.CombatRoll;
import java.util.ArrayList;
import java.util.List;

/**
 * Immutable combat report produced by every physical attack resolution.
 */
public record CombatResult(
        String attackerName,
        String defenderName,
        String weaponLabel,
        int attackDiceCount,
        CombatRoll attackRoll,
        int effectiveSkulls,
        int defenseDiceCount,
        CombatRoll defenseRoll,
        int blockedShields,
        int damageDealt,
        int defenderRemainingHp,
        int defenderMaxHp,
        boolean defenderDefeated,
        String consumedWeaponName,
        boolean armorDegraded,
        boolean armorBroken,
        List<String> notes) {

    public CombatResult {
        notes = List.copyOf(notes);
    }

    public List<String> formatLogLines() {
        List<String> lines = new ArrayList<>();
        lines.add(
                attackerName
                        + " attacks "
                        + defenderName
                        + " ("
                        + weaponLabel
                        + ", "
                        + attackDiceCount
                        + "d): "
                        + attackRoll.formatFaces()
                        + " -> "
                        + effectiveSkulls
                        + " Skull(s).");
        lines.add(
                "  "
                        + defenderName
                        + " defends ("
                        + defenseDiceCount
                        + "d): "
                        + defenseRoll.formatFaces()
                        + " -> "
                        + blockedShields
                        + " blocked, "
                        + damageDealt
                        + " dmg ("
                        + defenderRemainingHp
                        + "/"
                        + defenderMaxHp
                        + " HP).");
        if (consumedWeaponName != null) {
            lines.add("  Thrown " + consumedWeaponName + " was consumed on impact.");
        }
        if (armorBroken) {
            lines.add("  " + defenderName + "'s armor shattered under the blow!");
        } else if (armorDegraded) {
            lines.add("  " + defenderName + "'s armor absorbed impact (-1 durability).");
        }
        lines.addAll(notes);
        return lines;
    }
}
