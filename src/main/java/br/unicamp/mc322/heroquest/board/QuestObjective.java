package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.entity.monster.Monster;

/**
 * Victory condition strategies for a dungeon quest with constant-specific evaluation and descriptions.
 */
public enum QuestObjective {
    /** Classic HeroQuest mode: slay every monster on the dungeon board. */
    CLEAR_ALL_MONSTERS {
        @Override
        public boolean isExitUnlocked(DungeonBoard board) {
            return board.getAliveMonsters().isEmpty();
        }

        @Override
        public String describeProgress(DungeonBoard board) {
            return "Defeat all monsters (" + board.getAliveMonsters().size() + " remaining)";
        }
    },
    /** Slay all monsters on the floor, then interact with the unlocked Exit Stairs (>>). */
    CLEAR_AND_ESCAPE {
        @Override
        public boolean isExitUnlocked(DungeonBoard board) {
            return board.getAliveMonsters().isEmpty();
        }

        @Override
        public String describeProgress(DungeonBoard board) {
            int remaining = board.getAliveMonsters().size();
            return remaining > 0
                    ? "Slay dungeon monsters (" + remaining + " left), then reach Stairs [>>]"
                    : "Stairs [>>] UNLOCKED! Step on [>>] and press [F] to finish!";
        }
    },
    /** Slay the Dungeon Boss (Dread Sorcerer), then escape via the Exit Stairs (>>). */
    SLAY_BOSS_AND_ESCAPE {
        @Override
        public boolean isExitUnlocked(DungeonBoard board) {
            return board.getAllMonsters().stream().noneMatch(m -> m.isBoss() && m.isAlive());
        }

        @Override
        public String describeProgress(DungeonBoard board) {
            boolean bossAlive =
                    board.getAllMonsters().stream().anyMatch(m -> m.isBoss() && m.isAlive());
            return bossAlive
                    ? "Slay the Dread Sorcerer [DS] in Zargon's Sanctum, then escape via [>>]"
                    : "Dread Sorcerer SLAIN! Reach Stairs [>>] and press [F] to claim victory!";
        }
    };

    public abstract boolean isExitUnlocked(DungeonBoard board);

    public abstract String describeProgress(DungeonBoard board);
}
