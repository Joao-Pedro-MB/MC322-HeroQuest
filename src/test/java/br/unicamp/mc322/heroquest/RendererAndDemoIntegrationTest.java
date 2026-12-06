package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.dice.RandomDiceRoller;
import br.unicamp.mc322.heroquest.engine.DemoAgent;
import br.unicamp.mc322.heroquest.engine.GameEngine;
import br.unicamp.mc322.heroquest.engine.QuestResult;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.ui.AnsiPalette;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RendererAndDemoIntegrationTest {

    @Test
    void renderedClassicBoardHasExact79ColumnsWithAndWithoutAnsiColor() {
        Barbarian hero = new Barbarian("WidthTester");
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);

        for (boolean color : new boolean[] {false, true}) {
            ConsoleRenderer renderer = new ConsoleRenderer(new AnsiPalette(color));
            List<String> lines = renderer.renderBoardLines(board);
            assertEquals(DungeonBoard.CLASSIC_ROWS * 2 + 1, lines.size());
            for (int i = 0; i < lines.size(); i++) {
                String stripped = AnsiPalette.stripAnsi(lines.get(i));
                assertEquals(
                        79,
                        stripped.length(),
                        "Line " + i + " drifted width (color=" + color + "): " + stripped);
            }
        }
    }

    @Test
    void scriptedInteractiveCliSessionHandlesCommandsAndCleanEof() {
        // Mode 2 (Classic), Class 1 (Barbarian), Name "Arthur", Help, Search, Move 'ddp', End Turn, Quit
        String scriptedInput = String.join("\n", "2", "1", "Arthur", "H", "S", "M", "ddp", "E", "Q") + "\n";
        StringWriter outBuf = new StringWriter();
        GameEngine engine =
                new GameEngine(
                        new BufferedReader(new StringReader(scriptedInput)),
                        new PrintWriter(outBuf),
                        new RandomDiceRoller(42L),
                        new ConsoleRenderer(new AnsiPalette(false)));

        assertDoesNotThrow(engine::runInteractiveSession);
        String transcript = outBuf.toString();
        assertTrue(transcript.contains("Arthur"));
        assertTrue(transcript.contains("HEROQUEST LEGEND"));
        assertTrue(transcript.contains("Exiting dungeon"));
    }

    @Test
    void interactiveSessionHandlesAbruptEofWithoutThrowing() {
        StringWriter outBuf = new StringWriter();
        GameEngine engine =
                new GameEngine(
                        new BufferedReader(new StringReader("1\n2\nGimli\n")),
                        new PrintWriter(outBuf),
                        new RandomDiceRoller(99L),
                        new ConsoleRenderer(new AnsiPalette(false)));
        assertDoesNotThrow(engine::runInteractiveSession);
    }

    @ParameterizedTest
    @EnumSource(HeroArchetype.class)
    void demoAgentRunsEndToEndCleanlyForEveryHeroArchetype(HeroArchetype archetype) {
        StringWriter outBuf = new StringWriter();
        DemoAgent agent =
                new DemoAgent(
                        new RandomDiceRoller(42L),
                        new ConsoleRenderer(new AnsiPalette(false)),
                        new PrintWriter(outBuf));

        QuestResult result = agent.runDemo(archetype);
        assertTrue(result == QuestResult.VICTORY || result == QuestResult.DEFEAT);
        String transcript = outBuf.toString();
        assertTrue(transcript.contains("Demo " + archetype.displayName()));
        assertTrue(transcript.contains("VICTORY!") || transcript.contains("DEFEAT!"));
    }

    @Test
    void actionBarAndHelpLegendFitWithin79ColumnsForEveryHeroAndMode() {
        ConsoleRenderer renderer = new ConsoleRenderer(new AnsiPalette(true));
        for (HeroArchetype archetype : HeroArchetype.values()) {
            var hero = archetype.createHero("TestHero");
            for (boolean tty : new boolean[] {true, false}) {
                for (String line : renderer.renderActionBar(hero, tty).split("\n")) {
                    String stripped = AnsiPalette.stripAnsi(line);
                    assertTrue(
                            stripped.length() <= 79,
                            "ActionBar exceeded 79 cols (" + stripped.length() + "): " + stripped);
                }
            }
        }
        for (String line : renderer.renderHelpAndLegend().split("\n")) {
            String stripped = AnsiPalette.stripAnsi(line);
            assertTrue(
                    stripped.length() <= 79,
                    "Help line exceeded 79 cols (" + stripped.length() + "): " + stripped);
        }
    }
}
