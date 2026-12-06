package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.ClassicBoardTopology;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.ProceduralMapGenerator;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.board.StepOutcome;
import br.unicamp.mc322.heroquest.dice.RandomDiceRoller;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Dwarf;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TrapType;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.exception.IllegalMoveException;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DungeonBoardAndGeneratorTest {

    @Test
    void classicBoardTopologyIsSymmetricAndAll494TilesReachable() {
        DungeonBoard board =
                new DungeonBoard(
                        DungeonBoard.CLASSIC_ROWS,
                        DungeonBoard.CLASSIC_COLS,
                        "Classic",
                        "Test",
                        QuestObjective.CLEAR_ALL_MONSTERS);
        ClassicBoardTopology.applyTo(board);

        // Verify exact symmetry on every interior edge
        for (int r = 0; r < board.getRows(); r++) {
            for (int c = 0; c < board.getCols(); c++) {
                Position p = new Position(r, c);
                for (Direction d : Direction.values()) {
                    Position n = p.translate(d);
                    if (board.isInBounds(n)) {
                        assertEquals(
                                board.getEdge(p, d),
                                board.getEdge(n, d.opposite()),
                                "Asymmetric edge between " + p + " and " + n);
                    }
                }
            }
        }

        Set<Position> reachable = board.computeReachablePositions(new Position(0, 0), true);
        assertEquals(DungeonBoard.CLASSIC_ROWS * DungeonBoard.CLASSIC_COLS, reachable.size());
    }

    @Test
    void closedDoorBlocksLineOfSightAndOpensWhenHeroStepsThrough() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "DoorTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        // Wall off room 1 (rows 0..2, cols 2..4) with a single closed door at (1,1)->EAST
        board.defineRoom(1, 0, 2, 2, 4);
        for (int r = 0; r <= 2; r++) {
            board.setEdge(new Position(r, 1), Direction.EAST, EdgeType.WALL);
        }
        for (int c = 2; c <= 4; c++) {
            board.setEdge(new Position(2, c), Direction.SOUTH, EdgeType.WALL);
        }
        board.setEdge(new Position(1, 1), Direction.EAST, EdgeType.CLOSED_DOOR);

        Goblin sleepingGoblin = new Goblin(new Position(1, 3));
        board.spawnMonster(sleepingGoblin);

        Barbarian hero = new Barbarian("Kael");
        board.placeHero(hero, new Position(1, 1));

        assertFalse(board.hasLineOfSight(new Position(1, 1), new Position(1, 3)));
        assertEquals(Visibility.UNEXPLORED, board.getVisibility(new Position(1, 3)));
        assertFalse(sleepingGoblin.isAlerted());

        StepOutcome outcome = board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        assertTrue(outcome.openedDoor());
        assertEquals(EdgeType.OPEN_DOOR, board.getEdge(new Position(1, 1), Direction.EAST));
        assertEquals(new Position(1, 2), hero.getPosition());
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(1, 3)));
        assertTrue(sleepingGoblin.isAlerted());
    }

    @Test
    void threeStateFogOfWarRetainsExploredMemory() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "FogTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        // L-shaped wall blocking view from (3,3) back to (0,0)
        board.setEdge(new Position(0, 1), Direction.EAST, EdgeType.WALL);
        board.setEdge(new Position(1, 1), Direction.EAST, EdgeType.WALL);
        board.setEdge(new Position(2, 0), Direction.SOUTH, EdgeType.WALL);
        board.setEdge(new Position(2, 1), Direction.SOUTH, EdgeType.WALL);

        Barbarian hero = new Barbarian("Scout");
        board.placeHero(hero, new Position(0, 0));
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 0)));
        assertEquals(Visibility.UNEXPLORED, board.getVisibility(new Position(0, 3)));

        board.teleportCharacter(hero, new Position(0, 3));
        assertEquals(Visibility.EXPLORED_FOG, board.getVisibility(new Position(0, 0)));
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 3)));
    }

    @Test
    void floorPropsAreNeverOverwrittenWhenHeroWalksOverThem() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "PropTest", "Test", QuestObjective.CLEAR_AND_ESCAPE);
        TreasureChest chest = new TreasureChest(new Position(0, 1));
        AncientShrine shrine = new AncientShrine(new Position(0, 2));
        StairsExit stairs = new StairsExit(new Position(0, 3));
        board.placeProp(chest);
        board.placeProp(shrine);
        board.placeProp(stairs);

        Barbarian hero = new Barbarian("Walker");
        board.placeHero(hero, new Position(0, 0));

        board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        board.moveHeroStep(Direction.EAST, new FixedDiceRoller());

        assertSame(chest, board.getPropAt(new Position(0, 1)).orElseThrow());
        assertSame(shrine, board.getPropAt(new Position(0, 2)).orElseThrow());
        assertSame(stairs, board.getPropAt(new Position(0, 3)).orElseThrow());
    }

    @Test
    void pitTrapTriggersOnceHaltsMovementAndNeverRepeats() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "TrapTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Trap pit = new Trap(new Position(0, 1), TrapType.PIT);
        board.placeProp(pit);

        Barbarian hero = new Barbarian("Careless");
        board.placeHero(hero, new Position(0, 0));

        assertFalse(pit.isRevealed());
        StepOutcome step = board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        assertTrue(step.haltedMovement());
        assertTrue(pit.isRevealed());
        assertFalse(pit.isActive());
        assertEquals(6, hero.getCurrentHp());

        // Walking back and stepping over spent trap deals 0 damage
        board.moveHeroStep(Direction.WEST, new FixedDiceRoller());
        StepOutcome second = board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        assertFalse(second.haltedMovement());
        assertEquals(6, hero.getCurrentHp());
    }

    @Test
    void wallBlocksMovementWithIllegalMoveException() {
        DungeonBoard board = new DungeonBoard(5, 5, "WallTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        board.setEdge(new Position(0, 0), Direction.EAST, EdgeType.WALL);
        Barbarian hero = new Barbarian("Bumper");
        board.placeHero(hero, new Position(0, 0));

        assertThrows(
                IllegalMoveException.class,
                () -> board.moveHeroStep(Direction.EAST, new FixedDiceRoller()));
        assertEquals(new Position(0, 0), hero.getPosition());
    }

    @Test
    void dwarfAutoDetectsAdjacentTrapsAndSearchRevealsAndNeutralizesChests() throws Exception {
        DungeonBoard board = new DungeonBoard(5, 5, "SearchTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Trap trap = new Trap(new Position(0, 2), TrapType.SPEAR);
        TreasureChest chest = new TreasureChest(new Position(1, 1));
        board.placeProp(trap);
        board.placeProp(chest);

        Dwarf dwarf = new Dwarf("Balin");
        board.placeHero(dwarf, new Position(0, 0));
        assertFalse(trap.isRevealed());

        // Moving to (0,1) puts Dwarf orthogonally adjacent to (0,2) -> auto-detected!
        StepOutcome outcome = board.moveHeroStep(Direction.EAST, new FixedDiceRoller());
        assertTrue(trap.isRevealed());
        assertTrue(outcome.events().stream().anyMatch(e -> e.contains("Dwarf Trap Sense")));

        // Search inspects chest so draw=9 needle trap does NOT hurt Hero
        board.searchNearby(dwarf);
        String chestMsg = chest.open(dwarf, new FixedDiceRoller().withNextInts(10, 9));
        assertFalse(chestMsg.contains("needle trap"));
        assertEquals(dwarf.getMaxHp(), dwarf.getCurrentHp());
    }

    @Test
    void proceduralGeneratorCreatesReachablePopulatedDungeonsAcrossSeeds() {
        for (long seed : new long[] {1L, 42L, 999L}) {
            Barbarian hero = new Barbarian("Explorer");
            DungeonBoard board =
                    ProceduralMapGenerator.generate(
                            hero,
                            new RandomDiceRoller(seed),
                            "Proc-" + seed,
                            "Briefing",
                            QuestObjective.CLEAR_AND_ESCAPE,
                            8,
                            6,
                            5);
            assertEquals(8, board.getAliveMonsters().size());
            assertTrue(board.findExitStairsPosition().isPresent());

            Set<Position> reachable = board.computeReachablePositions(new Position(0, 0), true);
            for (var m : board.getAliveMonsters()) {
                assertTrue(reachable.contains(m.getPosition()));
            }
            assertTrue(reachable.contains(board.findExitStairsPosition().orElseThrow()));
        }
    }
}
