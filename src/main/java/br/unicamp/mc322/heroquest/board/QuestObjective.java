package br.unicamp.mc322.heroquest.board;

/**
 * Victory condition style for a dungeon quest.
 */
public enum QuestObjective {
    /** Classic HeroQuest mode: slay every monster on the dungeon board. */
    CLEAR_ALL_MONSTERS,
    /** Slay all monsters on the floor, then interact with the unlocked Exit Stairs (>>). */
    CLEAR_AND_ESCAPE,
    /** Slay the Dungeon Boss (Dread Sorcerer), then escape via the Exit Stairs (>>). */
    SLAY_BOSS_AND_ESCAPE
}
