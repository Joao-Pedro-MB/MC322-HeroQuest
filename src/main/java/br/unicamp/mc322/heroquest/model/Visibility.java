package br.unicamp.mc322.heroquest.model;

/**
 * Three-state fog-of-war visibility model for every cell on the dungeon board.
 */
public enum Visibility {
    UNEXPLORED,
    EXPLORED_FOG,
    VISIBLE
}
