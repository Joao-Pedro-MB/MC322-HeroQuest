package br.unicamp.mc322.heroquest.entity.monster;

import br.unicamp.mc322.heroquest.model.Position;
import java.util.List;

/**
 * Observer seam invoked during a monster's turn so UI adapters can animate visible monster
 * steps and attacks without introducing any I/O or sleep calls into domain classes.
 */
public interface MonsterActionObserver {

    MonsterActionObserver NO_OP = new MonsterActionObserver() {};

    default void onMonsterStepped(Monster monster, Position from, Position to) {}

    default void onMonsterActed(Monster monster, Position targetPos, List<String> logs) {}
}
