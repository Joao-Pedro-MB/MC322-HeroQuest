package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.item.weapon.Dagger;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import java.util.ArrayList;
import java.util.List;

/**
 * Fast hit-and-run skirmisher that dashes in to stab and retreats with leftover movement points.
 */
public final class Goblin extends Monster {

    public Goblin(Position initialPosition) {
        super(initialPosition, "Goblin", "Goblin Skirmisher", 1, 1, 2, 1, 8, 12, false);
        setMainHandWeapon(new Dagger());
    }

    @Override
    public String getMapToken() {
        return "GG";
    }

    @Override
    public RenderStyle getRenderStyle() {
        return RenderStyle.MONSTER_SKIRMISHER;
    }

    @Override
    protected List<String> performAiTurn(
            DungeonBoard board, Hero hero, DiceRoller dice, MonsterActionObserver observer) {
        List<String> logs = new ArrayList<>();
        int stepsUsed = moveToward(board, hero.getPosition(), getMovementPoints(), 1, observer);
        List<String> attackLogs = tryMeleeAttack(board, hero, dice, observer);
        logs.addAll(attackLogs);

        int remainingSteps = Math.min(2, getMovementPoints() - stepsUsed);
        if (!attackLogs.isEmpty() && remainingSteps > 0 && hero.isAlive()) {
            int retreated = retreatFrom(board, hero.getPosition(), remainingSteps, observer);
            if (retreated > 0) {
                logs.add("  Goblin darts back " + retreated + " tile(s) after striking!");
            }
        }
        return logs;
    }
}
