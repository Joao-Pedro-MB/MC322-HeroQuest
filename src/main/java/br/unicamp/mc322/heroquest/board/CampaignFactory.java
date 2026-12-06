package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.monster.DreadSorcerer;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.Skeleton;
import br.unicamp.mc322.heroquest.entity.monster.SkeletonMage;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TrapType;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Factory creating the 3-Quest HeroQuest Campaign as well as Classic and Procedural single-floor dungeons.
 */
public final class CampaignFactory {

    private CampaignFactory() {}

    /**
     * Quest 1 of 3: The Trial — tight tactical introduction in the western & central catacombs.
     */
    public static DungeonBoard createQuest1TheTrial(Hero hero) {
        DungeonBoard board =
                new DungeonBoard(
                        DungeonBoard.CLASSIC_ROWS,
                        DungeonBoard.CLASSIC_COLS,
                        "Quest 1/3: The Trial",
                        "Clear Zargon's vanguard patrolling the outer catacombs and descend the Exit Stairs [>>].",
                        QuestObjective.CLEAR_AND_ESCAPE);
        ClassicBoardTopology.applyTo(board);

        board.placeProp(new TreasureChest(new Position(0, 2)));
        board.placeProp(new TreasureChest(new Position(2, 3)));
        board.placeProp(new TreasureChest(new Position(6, 7)));
        board.placeProp(new Trap(new Position(2, 1), TrapType.SPEAR));
        board.placeProp(new Trap(new Position(0, 7), TrapType.PIT));
        board.placeProp(new Trap(new Position(5, 2), TrapType.POISON_DART));
        board.placeProp(new AncientShrine(new Position(2, 6)));
        board.placeProp(new StairsExit(new Position(8, 3)));

        board.spawnMonster(new Goblin(new Position(0, 7)));
        board.spawnMonster(new Goblin(new Position(2, 2)));
        board.spawnMonster(new Skeleton(new Position(2, 7)));
        board.spawnMonster(new Skeleton(new Position(6, 2)));
        board.spawnMonster(new OrcWarrior(new Position(7, 3)));

        board.placeHero(hero, new Position(0, 0));
        return board;
    }

    /**
     * Quest 2 of 3: The Forgotten Crypts — seeded procedural expedition with Skeleton Mages & hidden traps.
     */
    public static DungeonBoard createQuest2ForgottenCrypts(Hero hero, DiceRoller dice) {
        return ProceduralMapGenerator.generate(
                hero,
                dice,
                "Quest 2/3: The Forgotten Crypts",
                "Purge the undead casters haunting the crypts and reach the Exit Stairs [>>].",
                QuestObjective.CLEAR_AND_ESCAPE,
                7,
                6,
                5);
    }

    /**
     * Quest 3 of 3: Zargon's Sanctum — final Boss showdown against the Dread Sorcerer in central Room 11.
     */
    public static DungeonBoard createQuest3ZargonsSanctum(Hero hero) {
        DungeonBoard board =
                new DungeonBoard(
                        DungeonBoard.CLASSIC_ROWS,
                        DungeonBoard.CLASSIC_COLS,
                        "Quest 3/3: Zargon's Sanctum",
                        "Breach central Room 11, defeat the Dread Sorcerer [DS], and escape via the Exit Stairs [>>]!",
                        QuestObjective.SLAY_BOSS_AND_ESCAPE);
        ClassicBoardTopology.applyTo(board);

        board.placeProp(new TreasureChest(new Position(0, 3)));
        board.placeProp(new TreasureChest(new Position(2, 3)));
        board.placeProp(new TreasureChest(new Position(10, 14)));
        board.placeProp(new TreasureChest(new Position(15, 6)));
        board.placeProp(new Trap(new Position(3, 0), TrapType.SPEAR));
        board.placeProp(new Trap(new Position(9, 5), TrapType.PIT));
        board.placeProp(new Trap(new Position(9, 8), TrapType.POISON_DART));
        board.placeProp(new AncientShrine(new Position(7, 2)));
        board.placeProp(new StairsExit(new Position(9, 14)));

        // Outer guards along the approaches to Room 11
        board.spawnMonster(new Goblin(new Position(0, 6)));
        board.spawnMonster(new Skeleton(new Position(6, 3)));
        board.spawnMonster(new SkeletonMage(new Position(9, 4)));
        board.spawnMonster(new OrcWarrior(new Position(8, 11)));
        board.spawnMonster(new SkeletonMage(new Position(10, 11)));
        // Final Boss in central Room 11 (rows 7..11, cols 10..15)
        board.spawnMonster(new DreadSorcerer(new Position(9, 13)));

        board.placeHero(hero, new Position(0, 0));
        return board;
    }

    /**
     * Standalone Classic Dungeon faithful to the original MC322 DefaultMap monster placements.
     */
    public static DungeonBoard createClassicDungeon(Hero hero) {
        DungeonBoard board =
                new DungeonBoard(
                        DungeonBoard.CLASSIC_ROWS,
                        DungeonBoard.CLASSIC_COLS,
                        "Classic HeroQuest Dungeon",
                        "Explore the full 22-room HeroQuest board and vanquish every monster!",
                        QuestObjective.CLEAR_ALL_MONSTERS);
        ClassicBoardTopology.applyTo(board);

        board.placeProp(new TreasureChest(new Position(0, 1)));
        board.placeProp(new TreasureChest(new Position(2, 6)));
        board.placeProp(new TreasureChest(new Position(11, 13)));
        board.placeProp(new TreasureChest(new Position(15, 19)));
        board.placeProp(new Trap(new Position(1, 0), TrapType.SPEAR));
        board.placeProp(new Trap(new Position(6, 12), TrapType.PIT));
        board.placeProp(new Trap(new Position(12, 10), TrapType.POISON_DART));
        board.placeProp(new AncientShrine(new Position(4, 15)));
        board.placeProp(new StairsExit(new Position(17, 24)));

        board.spawnMonster(new Goblin(new Position(0, 5)));
        board.spawnMonster(new Goblin(new Position(13, 15)));
        board.spawnMonster(new Goblin(new Position(7, 7)));
        board.spawnMonster(new Skeleton(new Position(9, 9)));
        board.spawnMonster(new Skeleton(new Position(7, 13)));
        board.spawnMonster(new Skeleton(new Position(14, 8)));
        board.spawnMonster(new SkeletonMage(new Position(8, 23)));
        board.spawnMonster(new SkeletonMage(new Position(5, 3)));

        board.placeHero(hero, new Position(0, 0));
        return board;
    }

    /**
     * Standalone Seeded Procedural Dungeon.
     */
    public static DungeonBoard createProceduralDungeon(Hero hero, DiceRoller dice) {
        return ProceduralMapGenerator.generate(
                hero,
                dice,
                "Procedural HeroQuest Dungeon",
                "A freshly seeded dungeon filled with monsters, chests, and hidden traps. Clear all monsters!",
                QuestObjective.CLEAR_ALL_MONSTERS,
                9,
                7,
                6);
    }
}
