package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import br.unicamp.mc322.heroquest.spell.Spell;
import java.util.Optional;

/**
 * Ancient dungeon sanctuary granting a one-time restoration of HP and a spent spell (or gold).
 */
public final class AncientShrine extends PropEntity {

    private boolean used;

    public AncientShrine(Position initialPosition) {
        super(initialPosition);
    }

    @Override
    public String getName() {
        return used ? "Depleted Shrine" : "Ancient Shrine";
    }

    public boolean isUsed() {
        return used;
    }

    @Override
    public String getMapToken() {
        return used ? "--" : "++";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return used ? RenderStyle.PROP_DEPLETED : RenderStyle.SHRINE_ACTIVE;
    }

    @Override
    public PropStepReaction onHeroStepped(Hero hero, boolean exitUnlocked) {
        if (!used) {
            return PropStepReaction.note(
                    "You stand before an Ancient Shrine [++]. Press [F] to receive its blessing!");
        }
        return PropStepReaction.NONE;
    }

    @Override
    public Optional<PropInteraction> interact(Hero hero, DiceRoller dice, boolean exitUnlocked)
            throws InvalidActionException {
        if (used) {
            return Optional.empty();
        }
        return Optional.of(new PropInteraction(false, bless(hero)));
    }

    public String bless(Hero hero) throws InvalidActionException {
        if (used) {
            throw new InvalidActionException("The Ancient Shrine's blessing has already faded.");
        }
        this.used = true;
        int healed = hero.heal(4);
        Optional<Spell> restored = hero.restoreOneSpentSpell();
        if (restored.isPresent()) {
            return "Ancient Shrine blesses "
                    + hero.getName()
                    + ": +"
                    + healed
                    + " HP and recharged ["
                    + restored.get().getName()
                    + "]!";
        }
        hero.addGold(20);
        return "Ancient Shrine blesses "
                + hero.getName()
                + ": +"
                + healed
                + " HP and +20g offering!";
    }
}
