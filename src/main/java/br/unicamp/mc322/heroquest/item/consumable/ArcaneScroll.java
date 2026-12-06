package br.unicamp.mc322.heroquest.item.consumable;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.item.ConsumableItem;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.Spell;
import java.util.Optional;

/**
 * Inscribed scroll that recharges 1 spent spell or inscribes a one-shot Magic Missile for any hero.
 */
public final class ArcaneScroll extends ConsumableItem {

    public ArcaneScroll() {
        super(
                "Arcane Scroll",
                "Restores 1 spent spell, or adds a one-shot Magic Missile to your spellbook.",
                40);
    }

    @Override
    public String consume(Hero hero, DungeonBoard board, DiceRoller dice) {
        Optional<Spell> restored = hero.restoreOneSpentSpell();
        if (restored.isPresent()) {
            return hero.getName()
                    + " read an Arcane Scroll and recharged ["
                    + restored.get().getName()
                    + "].";
        }
        hero.addTemporarySpell(new MagicMissile());
        return hero.getName()
                + " read an Arcane Scroll and inscribed a one-shot [Magic Missile]!";
    }
}
