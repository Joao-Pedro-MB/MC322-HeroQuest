package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.exception.GameRuleException;
import br.unicamp.mc322.heroquest.item.weapon.Broadsword;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import br.unicamp.mc322.heroquest.spell.Fireball;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.SpellEffectResult;
import br.unicamp.mc322.heroquest.spell.Tempest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Zargon's Dread Sorcerer Boss: summons an undead Skeleton bodyguard once when engaged,
 * hurls Fireball / Tempest / Magic Missile from range, and cleaves in melee.
 */
public final class DreadSorcerer extends Monster {

    private boolean summonedMinion;

    public DreadSorcerer(Position initialPosition) {
        super(initialPosition, "Dread Sorcerer", "Zargon's Champion", 1, 3, 8, 6, 5, 100, true);
        setMainHandWeapon(new Broadsword());
        registerStartingSpell(new Fireball());
        registerStartingSpell(new Tempest());
        registerStartingSpell(new MagicMissile());
    }

    @Override
    public String getMapToken() {
        return "DS";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.MONSTER_BOSS;
    }

    public boolean hasSummonedMinion() {
        return summonedMinion;
    }

    @Override
    protected List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        List<String> logs = new ArrayList<>();

        if (!summonedMinion) {
            Optional<Position> spawnTile = board.findAdjacentFreeTile(getPosition());
            if (spawnTile.isPresent()) {
                Skeleton guard = new Skeleton(spawnTile.get());
                guard.setAlerted(true);
                board.spawnMonster(guard);
                summonedMinion = true;
                String summonLine =
                        "Dread Sorcerer chants a dark rite and SUMMONS a Skeleton at "
                                + spawnTile.get().formatCoord()
                                + "!";
                logs.add(summonLine);
                observer.onMonsterActed(this, spawnTile.get(), List.of(summonLine));
            }
        }

        int dist = getPosition().manhattanDistanceTo(hero.getPosition());
        if (canCastSpells()
                && dist >= 1
                && dist <= 5
                && board.hasLineOfSight(getPosition(), hero.getPosition())) {
            try {
                SpellEffectResult res = castSpell(0, hero.getPosition(), board, dice);
                logs.addAll(res.logLines());
                observer.onMonsterActed(this, hero.getPosition(), res.logLines());
                return logs;
            } catch (GameRuleException ignored) {
                // Fall back to advance & melee
            }
        }

        moveToward(board, hero.getPosition(), getMovementPoints(), 1, observer);
        logs.addAll(tryMeleeAttack(board, hero, dice, observer));
        return logs;
    }
}
