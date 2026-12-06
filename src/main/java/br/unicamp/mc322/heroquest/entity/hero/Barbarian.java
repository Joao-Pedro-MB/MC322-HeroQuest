package br.unicamp.mc322.heroquest.entity.hero;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.entity.CombatResult;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.weapon.Broadsword;
import br.unicamp.mc322.heroquest.model.Team;
import java.util.ArrayList;
import java.util.List;

/**
 * Barbarian hero: highest Body Points, Battle Fury passive at low HP, and Whirlwind Cleave ability.
 */
public final class Barbarian extends Hero {

    public Barbarian(String name) {
        super(name, HeroArchetype.BARBARIAN, 3, 2, 8, 2);
        equipStartingWeaponSilently(new Broadsword());
        addStartingItemSilently(new HealingPotion());
    }

    @Override
    protected int getPassiveAttackBonus(int distance) {
        return (getCurrentHp() <= getMaxHp() / 2) ? 1 : 0;
    }

    @Override
    public String getClassAbilityName() {
        return "Whirlwind Cleave";
    }

    @Override
    public String getClassAbilityDescription() {
        return "Strike ALL orthogonally adjacent enemies at once with +1 bonus Attack Die.";
    }

    @Override
    public List<String> useClassAbility(DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (!isClassAbilityReady()) {
            throw new InvalidActionException("Whirlwind Cleave was already used in this quest.");
        }
        List<Character> adjacentEnemies =
                board.getOrthogonalCharacters(getPosition()).stream()
                        .filter(c -> c.isAlive() && c.getTeam() == Team.MONSTER)
                        .toList();
        if (adjacentEnemies.isEmpty()) {
            throw new InvalidActionException(
                    "Whirlwind Cleave requires at least one orthogonally adjacent enemy.");
        }
        markClassAbilityUsed();
        List<String> logs = new ArrayList<>();
        logs.add(getName() + " unleashes WHIRLWIND CLEAVE!");
        int diceCount = getEffectiveAttackDice(1) + 1;
        for (Character enemy : adjacentEnemies) {
            CombatResult result =
                    resolveAttackRoll(
                            enemy, "Whirlwind Cleave", diceCount, 1, board, dice, false);
            logs.addAll(result.formatLogLines());
        }
        return logs;
    }
}
