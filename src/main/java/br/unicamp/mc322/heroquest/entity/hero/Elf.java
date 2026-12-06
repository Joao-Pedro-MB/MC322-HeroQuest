package br.unicamp.mc322.heroquest.entity.hero;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.exception.OutOfRangeException;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.item.weapon.ShortSword;
import br.unicamp.mc322.heroquest.spell.SimpleHeal;
import br.unicamp.mc322.heroquest.spell.Tempest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Elf hero: agile hybrid spellsword with +1 movement, healing/control magic, and Starlight Volley.
 */
public final class Elf extends Hero {

    public Elf(String name) {
        super(name, HeroArchetype.ELF, 2, 2, 6, 4);
        equipStartingWeaponSilently(new ShortSword());
        equipStartingWeaponSilently(new Dagger());
        addStartingItemSilently(new HealingPotion());
        registerStartingSpell(new SimpleHeal());
        registerStartingSpell(new Tempest());
    }

    @Override
    public int getMovementBonus() {
        return 1;
    }

    @Override
    public String getClassAbilityName() {
        return "Starlight Volley";
    }

    @Override
    public String getClassAbilityDescription() {
        return "Loose a 4-die ranged strike against the nearest visible monster within 5 tiles in LOS.";
    }

    @Override
    public List<String> useClassAbility(DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (!isClassAbilityReady()) {
            throw new InvalidActionException("Starlight Volley was already used in this quest.");
        }
        Monster target =
                board.getAliveMonsters().stream()
                        .filter(m -> getPosition().manhattanDistanceTo(m.getPosition()) <= 5)
                        .filter(m -> board.hasLineOfSight(getPosition(), m.getPosition()))
                        .min(Comparator.comparingInt(m -> getPosition().manhattanDistanceTo(m.getPosition())))
                        .orElseThrow(
                                () ->
                                        new OutOfRangeException(
                                                "No monster in line of sight within 5 tiles for Starlight Volley."));
        markClassAbilityUsed();
        int distance = getPosition().manhattanDistanceTo(target.getPosition());
        List<String> logs = new ArrayList<>();
        logs.add(getName() + " unleashes STARLIGHT VOLLEY!");
        CombatResult result =
                resolveAttackRoll(target, "Starlight Volley", 4, distance, board, dice, false);
        logs.addAll(result.formatLogLines());
        return logs;
    }
}
