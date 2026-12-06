package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.BoardEntity;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.model.Position;
import java.util.Optional;

/**
 * Abstract base class for dungeon floor props (chests, traps, shrines, exit stairs)
 * stored on the board's dedicated prop layer so characters walking over them never erase them.
 * Exposes polymorphic lifecycle hooks so callers never chain {@code instanceof} checks.
 */
public abstract class PropEntity extends BoardEntity {

    protected PropEntity(Position initialPosition) {
        super(initialPosition);
    }

    @Override
    public boolean blocksMovement() {
        return false;
    }

    @Override
    public boolean blocksVision() {
        return false;
    }

    /**
     * Whether this prop should currently be drawn visibly on a visible or explored tile.
     */
    public boolean isVisibleToHero() {
        return true;
    }

    /**
     * Invoked when a Hero steps onto this prop's tile.
     */
    public PropStepReaction onHeroStepped(Hero hero, boolean exitUnlocked) {
        return PropStepReaction.NONE;
    }

    /**
     * Invoked when a Hero searches the area containing this prop.
     */
    public Optional<String> onSearched() {
        return Optional.empty();
    }

    /**
     * Invoked when a Dwarf passes orthogonally adjacent to this prop (auto-spot traps).
     */
    public Optional<String> onAutoDetected() {
        return Optional.empty();
    }

    /**
     * Invoked when a Hero actively presses [F] Interact on or orthogonally adjacent to this prop.
     */
    public Optional<PropInteraction> interact(Hero hero, DiceRoller dice, boolean exitUnlocked)
            throws GameRuleException {
        return Optional.empty();
    }

    /**
     * Returns {@code true} if this prop is a revealed active hazard that blocks safe passage.
     */
    public boolean isRevealedActiveHazard() {
        return false;
    }

    /**
     * Returns {@code true} if this prop represents the quest's exit stairs.
     */
    public boolean isExitStairs() {
        return false;
    }

    /**
     * Polymorphic disarm hook overridden by disarmable hazards such as {@link Trap}.
     */
    public Optional<String> tryDisarm(Hero hero, DiceRoller dice) throws GameRuleException {
        return Optional.empty();
    }
}
