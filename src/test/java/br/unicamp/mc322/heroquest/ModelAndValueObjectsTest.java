package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.engine.GameEngine;
import br.unicamp.mc322.heroquest.engine.QuestResult;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Wizard;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.exception.InvalidActionException;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.ui.AnsiPalette;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ModelAndValueObjectsTest {

    @ParameterizedTest
    @CsvSource({
        "W, NORTH",
        "w, NORTH",
        "N, NORTH",
        "S, SOUTH",
        "A, WEST",
        "D, EAST",
        "east, EAST"
    })
    void directionParserSupportsWasdAndCardinalAliases(String input, Direction expected) {
        assertEquals(expected, Direction.fromInput(input).orElseThrow());
    }

    @Test
    void directionOppositeIsSymmetricAndUnknownReturnsEmpty() {
        for (Direction d : Direction.values()) {
            assertEquals(d, d.opposite().opposite());
        }
        assertTrue(Direction.fromInput("xyz").isEmpty());
        assertTrue(Direction.fromInput("").isEmpty());
    }

    @Test
    void positionCalculationsAreAccurate() {
        Position a = new Position(2, 3);
        Position b = new Position(5, 7);
        assertEquals(7, a.manhattanDistanceTo(b));
        assertEquals(4, a.chebyshevDistanceTo(b));
        assertFalse(a.isOrthogonalTo(b));
        assertTrue(a.isOrthogonalTo(new Position(2, 9)));
        assertEquals(new Position(1, 3), a.translate(Direction.NORTH));
        assertEquals("(2,3)", a.formatCoord());
    }

    @Test
    void edgeTypeMovementAndVisionRulesMatchHeroQuest() {
        assertFalse(EdgeType.OPEN.blocksMovement(false));
        assertFalse(EdgeType.OPEN.blocksVision());
        assertTrue(EdgeType.WALL.blocksMovement(true));
        assertTrue(EdgeType.WALL.blocksVision());
        assertTrue(EdgeType.CLOSED_DOOR.blocksMovement(false));
        assertFalse(EdgeType.CLOSED_DOOR.blocksMovement(true));
        assertTrue(EdgeType.CLOSED_DOOR.blocksVision());
        assertFalse(EdgeType.OPEN_DOOR.blocksMovement(false));
        assertFalse(EdgeType.OPEN_DOOR.blocksVision());
    }

    @Test
    void ancientShrineBlessesOnceAndRejectsSecondUse() throws Exception {
        Wizard wizard = new Wizard("Albus");
        wizard.applyDirectDamage(3);
        wizard.castSpell(3, null, new DungeonBoard(3, 3, "T", "B", QuestObjective.CLEAR_ALL_MONSTERS), new FixedDiceRoller().withD6(1));
        AncientShrine shrine = new AncientShrine(new Position(1, 1));
        String msg = shrine.bless(wizard);
        assertTrue(shrine.isUsed());
        assertEquals("--", shrine.getMapToken());
        assertTrue(msg.contains("recharged [Simple Heal]"));
        assertEquals(wizard.getMaxHp(), wizard.getCurrentHp());
        assertThrows(InvalidActionException.class, () -> shrine.bless(wizard));
    }

    @Test
    void treasureChestOpensOnceAndRejectsReopening() throws Exception {
        Barbarian hero = new Barbarian("Looter");
        TreasureChest chest = new TreasureChest(new Position(0, 1));
        String msg = chest.open(hero, new FixedDiceRoller().withNextInts(15, 0));
        assertTrue(chest.isOpened());
        assertEquals("cc", chest.getMapToken());
        assertTrue(msg.contains("Healing Potion"));
        assertEquals(30, hero.getGold()); // 15 + 15
        assertEquals(1, hero.getChestsOpened());
        assertThrows(InvalidActionException.class, () -> chest.open(hero, new FixedDiceRoller()));
    }

    @Test
    void heroPrepareForNextQuestResetsHpSpellsAndClassAbility() throws Exception {
        Wizard wizard = new Wizard("Elminster");
        DungeonBoard board = new DungeonBoard(5, 5, "T", "B", QuestObjective.CLEAR_ALL_MONSTERS);
        board.placeHero(wizard, new Position(0, 0));
        wizard.applyDirectDamage(3);
        wizard.useClassAbility(board, new FixedDiceRoller());
        assertFalse(wizard.isClassAbilityReady());

        wizard.prepareForNextQuest();
        assertEquals(wizard.getMaxHp(), wizard.getCurrentHp());
        assertTrue(wizard.isClassAbilityReady());
        assertEquals(6, wizard.getActiveSpells().size());
    }

    @Test
    void fullPlayQuestVictoryViaAttackAndExitStairs() {
        DungeonBoard board = new DungeonBoard(4, 4, "MiniQuest", "Clear & exit", QuestObjective.CLEAR_AND_ESCAPE);
        Barbarian hero = new Barbarian("Valiant");
        board.placeHero(hero, new Position(0, 0));
        board.spawnMonster(new Goblin(new Position(0, 1)));
        board.placeProp(new StairsExit(new Position(0, 2)));

        // Attack goblin (kills in 1 hit with skulls), move east twice and stop ('ddp'), interact [F] -> VICTORY!
        String commands = String.join("\n", "A", "M", "ddp", "F") + "\n";
        StringWriter out = new StringWriter();
        FixedDiceRoller dice =
                new FixedDiceRoller()
                        .defaultD6(4)
                        .defaultFace(CombatDieFace.SKULL);
        GameEngine engine =
                new GameEngine(
                        new BufferedReader(new StringReader(commands)),
                        new PrintWriter(out),
                        dice,
                        new ConsoleRenderer(new AnsiPalette(false)));

        QuestResult result = engine.playQuest(board);
        assertEquals(QuestResult.VICTORY, result);
        assertTrue(out.toString().contains("VICTORY!"));
        assertEquals(1, hero.getMonstersSlain());
    }
}
