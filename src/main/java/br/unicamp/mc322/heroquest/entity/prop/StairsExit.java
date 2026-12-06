package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.Optional;

/**
 * Exit staircase tile used to complete a quest once the primary quest objective is fulfilled.
 */
public final class StairsExit extends PropEntity {

    public StairsExit(Position initialPosition) {
        super(initialPosition);
    }

    @Override
    public String getName() {
        return "Exit Stairs";
    }

    @Override
    public String getMapToken() {
        return ">>";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.EXIT_STAIRS;
    }

    @Override
    public boolean isExitStairs() {
        return true;
    }

    @Override
    public PropStepReaction onHeroStepped(Hero hero, boolean exitUnlocked) {
        if (exitUnlocked) {
            return PropStepReaction.note(
                    "You reached the unlocked Exit Stairs [>>]! Press [F] to complete the quest!");
        }
        return PropStepReaction.note(
                "Exit Stairs [>>] are sealed until the quest objective is complete.");
    }

    @Override
    public Optional<PropInteraction> interact(Hero hero, DiceRoller dice, boolean exitUnlocked)
            throws InvalidActionException {
        if (!exitUnlocked) {
            throw new InvalidActionException(
                    "Exit Stairs [>>] remain sealed until the quest objective is complete!");
        }
        return Optional.of(
                new PropInteraction(
                        true, hero.getName() + " ascends the Exit Stairs in triumph!"));
    }
}
