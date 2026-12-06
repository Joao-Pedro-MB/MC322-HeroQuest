package br.unicamp.mc322.heroquest.item;

import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.exception.EquipmentRestrictionException;
import java.util.Objects;

/**
 * Abstract base class for equippable weapons and armor with class restriction rules.
 */
public abstract class Equipment implements Item {

    private final String name;
    private final String description;
    private final int goldValue;
    private final boolean wizardRestricted;

    protected Equipment(String name, String description, int goldValue, boolean wizardRestricted) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        if (goldValue < 0) {
            throw new IllegalArgumentException("goldValue must be >= 0");
        }
        this.goldValue = goldValue;
        this.wizardRestricted = wizardRestricted;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public int getGoldValue() {
        return goldValue;
    }

    public boolean isWizardRestricted() {
        return wizardRestricted;
    }

    public boolean isUsableBy(HeroArchetype archetype) {
        Objects.requireNonNull(archetype, "archetype must not be null");
        return !(wizardRestricted && archetype == HeroArchetype.WIZARD);
    }

    @Override
    public void validatePurchaseBy(Hero hero) throws EquipmentRestrictionException {
        if (!hero.canEquip(this)) {
            throw new EquipmentRestrictionException(
                    hero.getArchetypeTitle() + " cannot use " + getName() + ".");
        }
    }
}
