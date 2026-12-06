package br.unicamp.mc322.heroquest.item;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import java.util.Objects;

/**
 * Abstract base class for single-use consumables (potions, brews, scrolls, toolkits).
 */
public abstract class ConsumableItem implements Item {

    private final String name;
    private final String description;
    private final int goldValue;

    protected ConsumableItem(String name, String description, int goldValue) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        if (goldValue < 0) {
            throw new IllegalArgumentException("goldValue must be >= 0");
        }
        this.goldValue = goldValue;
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

    /**
     * Applies this consumable's effect to the hero and returns a concise event log message.
     */
    public abstract String consume(Hero hero, DungeonBoard board, DiceRoller dice)
            throws GameRuleException;

    @Override
    public String applyFromBackpack(Hero hero, DungeonBoard board, DiceRoller dice)
            throws GameRuleException {
        return hero.useConsumable(this, board, dice);
    }
}
