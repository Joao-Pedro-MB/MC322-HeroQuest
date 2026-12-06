package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.consumable.TrapToolkit;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.Objects;
import java.util.Optional;

/**
 * Hidden dungeon trap that blends into floor tiles until discovered or triggered,
 * and can be disarmed once revealed without ever dealing infinite repeat damage.
 */
public final class Trap extends PropEntity {

    private final TrapType type;
    private boolean revealed;
    private boolean active = true;

    public Trap(Position initialPosition, TrapType type) {
        super(initialPosition);
        this.type = Objects.requireNonNull(type, "type must not be null");
    }

    @Override
    public String getName() {
        return type.displayName();
    }

    public TrapType getType() {
        return type;
    }

    public boolean isRevealed() {
        return revealed;
    }

    public boolean isActive() {
        return active;
    }

    public boolean reveal() {
        if (!revealed && active) {
            revealed = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean isVisibleToHero() {
        return revealed;
    }

    @Override
    public String getMapToken() {
        if (!revealed) {
            return "..";
        }
        return active ? "XX" : "~~";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return active ? RenderStyle.TRAP_ACTIVE : RenderStyle.PROP_DEPLETED;
    }

    @Override
    public PropStepReaction onHeroStepped(Hero hero, boolean exitUnlocked) {
        if (!active) {
            return PropStepReaction.NONE;
        }
        String msg = trigger(hero);
        return PropStepReaction.trigger(type.endsMovement() || !hero.isAlive(), msg);
    }

    @Override
    public Optional<String> onSearched() {
        if (reveal()) {
            return Optional.of(
                    "Revealed hidden "
                            + getName()
                            + " [XX] at "
                            + getPosition().formatCoord()
                            + "!");
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> onAutoDetected() {
        if (reveal()) {
            return Optional.of(
                    "Dwarf Trap Sense: spotted a hidden "
                            + getName()
                            + " at "
                            + getPosition().formatCoord()
                            + "!");
        }
        return Optional.empty();
    }

    @Override
    public boolean isRevealedActiveHazard() {
        return revealed && active;
    }

    @Override
    public Optional<String> tryDisarm(Hero hero, DiceRoller dice) throws InvalidActionException {
        if (!isRevealedActiveHazard()) {
            return Optional.empty();
        }
        return Optional.of(attemptDisarm(hero, dice));
    }

    /**
     * Triggers the trap on a hero stepping onto this tile, deactivating it afterward.
     */
    public String trigger(Hero hero) {
        if (!active) {
            return "";
        }
        this.revealed = true;
        this.active = false;
        int dealt = hero.applyDirectDamage(type.damage());
        String suffix = type.endsMovement() ? " Movement halted!" : "";
        return "TRAP! "
                + hero.getName()
                + " triggered a "
                + type.displayName()
                + " for "
                + dealt
                + " dmg ("
                + hero.getCurrentHp()
                + "/"
                + hero.getMaxHp()
                + " HP)."
                + suffix;
    }

    /**
     * Attempts to disarm an adjacent revealed trap. Uses a {@link TrapToolkit} automatically if carried.
     */
    public String attemptDisarm(Hero hero, DiceRoller dice) throws InvalidActionException {
        if (!revealed) {
            throw new InvalidActionException("You must Search to reveal a trap before disarming it.");
        }
        if (!active) {
            throw new InvalidActionException("That trap is already disarmed or sprung.");
        }

        Optional<TrapToolkit> toolkit = hero.getInventory().findFirst(TrapToolkit.class);
        if (toolkit.isPresent()) {
            hero.getInventory().remove(toolkit.get());
            this.active = false;
            hero.recordTrapDisarmed();
            int salvage = hero.getTrapSalvageGold();
            hero.addGold(salvage);
            String goldNote = salvage > 0 ? " Salvaged " + salvage + "g!" : "";
            return hero.getName()
                    + " safely disarmed the "
                    + type.displayName()
                    + " using a Trap Toolkit!"
                    + goldNote;
        }

        int roll = dice.rollD6();
        int threshold = hero.getTrapDisarmRollThreshold();
        if (roll >= threshold) {
            this.active = false;
            hero.recordTrapDisarmed();
            int salvage = hero.getTrapSalvageGold();
            hero.addGold(salvage);
            String goldNote = salvage > 0 ? " Salvaged " + salvage + "g!" : "";
            return hero.getName()
                    + " disarmed the "
                    + type.displayName()
                    + " (d6="
                    + roll
                    + " >= "
                    + threshold
                    + ")!"
                    + goldNote;
        }

        this.active = false;
        int dealt = hero.applyDirectDamage(Math.max(1, type.damage() - 1));
        return hero.getName()
                + " fumbled disarming the "
                + type.displayName()
                + " (d6="
                + roll
                + " < "
                + threshold
                + ") and took "
                + dealt
                + " dmg ("
                + hero.getCurrentHp()
                + "/"
                + hero.getMaxHp()
                + " HP)!";
    }
}
