package br.unicamp.mc322.heroquest.item.consumable;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.item.ConsumableItem;

/**
 * Precision lockpicks and springs used automatically when disarming a revealed trap (100% success).
 */
public final class TrapToolkit extends ConsumableItem {

    public TrapToolkit() {
        super(
                "Trap Toolkit",
                "Consumed automatically during [D] Disarm Trap for guaranteed 100% safe disarm.",
                30);
    }

    @Override
    public String consume(Hero hero, DungeonBoard board, DiceRoller dice)
            throws InvalidActionException {
        throw new InvalidActionException(
                "Trap Toolkits are used automatically when you choose [D] Disarm Trap next to a revealed trap.");
    }
}
