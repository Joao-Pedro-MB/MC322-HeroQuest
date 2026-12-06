package br.unicamp.mc322.heroquest.entity.prop;

import br.unicamp.mc322.heroquest.entity.BoardEntity;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Abstract base class for dungeon floor props (chests, traps, shrines, exit stairs)
 * stored on the board's dedicated prop layer so characters walking over them never erase them.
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
     * Whether this prop should currently be drawn visibly on a visible tile.
     */
    public boolean isVisibleToHero() {
        return true;
    }
}
