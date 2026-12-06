package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.Skeleton;
import br.unicamp.mc322.heroquest.entity.monster.SkeletonMage;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TrapType;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.model.Position;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Generates seeded, BFS-verified procedural HeroQuest dungeons over the 19x26 classic topology,
 * guaranteeing every monster, chest, trap, shrine, and exit staircase is reachable from (0,0)
 * and never rolling 0 monsters.
 */
public final class ProceduralMapGenerator {

    private ProceduralMapGenerator() {}

    public static DungeonBoard generate(
            Hero hero,
            DiceRoller dice,
            String title,
            String briefing,
            QuestObjective objective,
            int monsterCount,
            int chestCount,
            int trapCount) {
        DungeonBoard board =
                new DungeonBoard(
                        DungeonBoard.CLASSIC_ROWS,
                        DungeonBoard.CLASSIC_COLS,
                        title,
                        briefing,
                        objective);
        ClassicBoardTopology.applyTo(board);

        Position start = new Position(0, 0);
        Set<Position> reachable = board.computeReachablePositions(start, true);
        List<Position> candidates = new ArrayList<>(reachable);
        candidates.sort(
                (a, b) -> {
                    int cmp = Integer.compare(a.row(), b.row());
                    return cmp != 0 ? cmp : Integer.compare(a.col(), b.col());
                });

        Set<Position> used = new HashSet<>();
        used.add(start);
        // Keep immediate spawn tiles clear of instant-death traps/monsters
        used.add(new Position(0, 1));
        used.add(new Position(1, 0));

        // Place Exit Stairs in the far eastern or southern wing
        Position exitPos =
                pickMatching(
                        candidates,
                        used,
                        dice,
                        p -> p.manhattanDistanceTo(start) >= 24 && board.getRoomId(p) > 0);
        board.placeProp(new StairsExit(exitPos));
        used.add(exitPos);

        // Place Ancient Shrine in a mid-dungeon chamber
        Position shrinePos =
                pickMatching(
                        candidates,
                        used,
                        dice,
                        p ->
                                p.manhattanDistanceTo(start) >= 10
                                        && p.manhattanDistanceTo(start) <= 22
                                        && board.getRoomId(p) > 0);
        board.placeProp(new AncientShrine(shrinePos));
        used.add(shrinePos);

        // Place Treasure Chests
        for (int i = 0; i < chestCount; i++) {
            Position chestPos =
                    pickMatching(
                            candidates, used, dice, p -> p.manhattanDistanceTo(start) >= 4);
            board.placeProp(new TreasureChest(chestPos));
            used.add(chestPos);
        }

        // Place Hidden Traps (avoid blocking doorways directly inside start corridor)
        TrapType[] trapTypes = TrapType.values();
        for (int i = 0; i < trapCount; i++) {
            Position trapPos =
                    pickMatching(
                            candidates, used, dice, p -> p.manhattanDistanceTo(start) >= 5);
            TrapType type = trapTypes[dice.nextInt(trapTypes.length)];
            board.placeProp(new Trap(trapPos, type));
            used.add(trapPos);
        }

        // Place Guaranteed Reachable Monsters (>= 1)
        int safeMonsterCount = Math.max(4, monsterCount);
        for (int i = 0; i < safeMonsterCount; i++) {
            Position pos =
                    pickMatching(
                            candidates, used, dice, p -> p.manhattanDistanceTo(start) >= 5);
            used.add(pos);
            int roll = dice.nextInt(10);
            Monster monster;
            if (roll < 3) {
                monster = new Goblin(pos);
            } else if (roll < 6) {
                monster = new Skeleton(pos);
            } else if (roll < 8) {
                monster = new SkeletonMage(pos);
            } else {
                monster = new OrcWarrior(pos);
            }
            board.spawnMonster(monster);
        }

        board.placeHero(hero, start);
        return board;
    }

    private static Position pickMatching(
            List<Position> candidates,
            Set<Position> used,
            DiceRoller dice,
            java.util.function.Predicate<Position> filter) {
        List<Position> pool =
                candidates.stream().filter(p -> !used.contains(p)).filter(filter).toList();
        if (pool.isEmpty()) {
            pool = candidates.stream().filter(p -> !used.contains(p)).toList();
        }
        return pool.get(dice.nextInt(pool.size()));
    }
}
