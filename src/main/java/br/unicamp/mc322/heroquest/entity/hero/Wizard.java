package br.unicamp.mc322.heroquest.entity.hero;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.consumable.HealingPotion;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.item.weapon.WizardStaff;
import br.unicamp.mc322.heroquest.spell.Fireball;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.SimpleHeal;
import br.unicamp.mc322.heroquest.spell.Teleport;
import br.unicamp.mc322.heroquest.spell.Tempest;
import java.util.List;

/**
 * Wizard hero: 6 Mind Points empowering offensive spells, broad 6-spell grimoire, and Arcane Meditate.
 * Restricted from heavy martial weapons and heavy armor via {@link HeroArchetype#WIZARD}.
 */
public final class Wizard extends Hero {

    public Wizard(String name) {
        super(name, HeroArchetype.WIZARD, 1, 2, 4, 6);
        equipStartingWeaponSilently(new WizardStaff());
        addStartingItemSilently(new Dagger());
        addStartingItemSilently(new Dagger());
        addStartingItemSilently(new HealingPotion());
        registerStartingSpell(new Fireball());
        registerStartingSpell(new MagicMissile());
        registerStartingSpell(new MagicMissile());
        registerStartingSpell(new SimpleHeal());
        registerStartingSpell(new Teleport());
        registerStartingSpell(new Tempest());
    }

    @Override
    public String getClassAbilityName() {
        return "Arcane Meditate";
    }

    @Override
    public String getClassAbilityDescription() {
        return "Channel arcane focus to recover a Magic Missile spell and heal 2 HP.";
    }

    @Override
    public List<String> useClassAbility(DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        if (!isClassAbilityReady()) {
            throw new InvalidActionException("Arcane Meditate was already used in this quest.");
        }
        markClassAbilityUsed();
        addTemporarySpell(new MagicMissile());
        int healed = heal(2);
        return List.of(
                getName()
                        + " channels ARCANE MEDITATE: inscribed [Magic Missile] and restored "
                        + healed
                        + " HP ("
                        + getCurrentHp()
                        + "/"
                        + getMaxHp()
                        + ").");
    }
}
