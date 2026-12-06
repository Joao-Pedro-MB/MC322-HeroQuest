package br.unicamp.mc322.heroquest;

import static org.junit.jupiter.api.Assertions.*;

import br.unicamp.mc322.heroquest.board.CampaignFactory;
import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.board.QuestObjective;
import br.unicamp.mc322.heroquest.dice.CombatDieFace;
import br.unicamp.mc322.heroquest.engine.GameEngine;
import br.unicamp.mc322.heroquest.engine.QuestResult;
import br.unicamp.mc322.heroquest.entity.hero.Barbarian;
import br.unicamp.mc322.heroquest.entity.hero.Dwarf;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.monster.MonsterActionObserver;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TrapType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import br.unicamp.mc322.heroquest.spell.Fireball;
import br.unicamp.mc322.heroquest.spell.MagicMissile;
import br.unicamp.mc322.heroquest.spell.SimpleHeal;
import br.unicamp.mc322.heroquest.spell.SpellVisualType;
import br.unicamp.mc322.heroquest.spell.Teleport;
import br.unicamp.mc322.heroquest.spell.Tempest;
import br.unicamp.mc322.heroquest.ui.AnimationDirector;
import br.unicamp.mc322.heroquest.ui.AnsiPalette;
import br.unicamp.mc322.heroquest.ui.BoardOverlay;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import br.unicamp.mc322.heroquest.ui.OverlayToken;
import br.unicamp.mc322.heroquest.ui.TerminalIO;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import org.junit.jupiter.api.Test;

class FogOfWarAndDynamicCliTest {

    @Test
    void circularTorchRadiusShroudsDistantCorridorAndTransitionsToExploredFog() throws Exception {
        Barbarian hero = new Barbarian("Torchbearer");
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);

        // At (0,0) with TORCH_RADIUS=6, distant corridor tiles (0,10) and (10,0) remain UNEXPLORED
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 0)));
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 4)));
        assertEquals(Visibility.UNEXPLORED, board.getVisibility(new Position(0, 10)));
        assertEquals(Visibility.UNEXPLORED, board.getVisibility(new Position(10, 0)));

        // Advance east past (0,7) -> (0,0) leaves active torch radius and enters EXPLORED_FOG
        board.teleportCharacter(hero, new Position(0, 8));
        assertEquals(Visibility.EXPLORED_FOG, board.getVisibility(new Position(0, 0)));
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 10)));
    }

    @Test
    void corridorMonsterOccludesLineOfSightBehindItself() {
        DungeonBoard board =
                new DungeonBoard(3, 8, "CorridorOcclusion", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Watcher");
        Goblin blocker = new Goblin(new Position(0, 3));
        board.spawnMonster(blocker);
        board.placeHero(hero, new Position(0, 0));

        assertTrue(board.hasLineOfSight(new Position(0, 0), new Position(0, 3)));
        assertEquals(Visibility.VISIBLE, board.getVisibility(new Position(0, 3)));
        assertFalse(board.hasLineOfSight(new Position(0, 0), new Position(0, 5)));
        assertEquals(Visibility.UNEXPLORED, board.getVisibility(new Position(0, 5)));
    }

    @Test
    void rendererShowsUnexploredFogExploredMemoryAndOverlayWithExact79Width() throws Exception {
        Barbarian hero = new Barbarian("RendererTest");
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);
        board.teleportCharacter(hero, new Position(0, 8)); // (0,0) is EXPLORED_FOG, (0,20) is UNEXPLORED

        BoardOverlay overlay =
                BoardOverlay.ofTokens(
                        Map.of(new Position(0, 9), new OverlayToken("**", 255, 220, 80, 160, 30, 20)),
                        1);

        for (boolean color : new boolean[] {false, true}) {
            ConsoleRenderer renderer = new ConsoleRenderer(new AnsiPalette(color));
            List<String> lines = renderer.renderBoardLines(board, overlay);
            String joined =
                    lines.stream().map(AnsiPalette::stripAnsi).reduce("", (a, b) -> a + "\n" + b);

            assertTrue(joined.contains("░░"), "Unexplored fog glyph should appear");
            assertTrue(joined.contains("··"), "Explored memory fog glyph should appear");
            assertTrue(joined.contains("**"), "Active BoardOverlay token should appear");
            for (int i = 0; i < lines.size(); i++) {
                assertEquals(
                        79,
                        AnsiPalette.stripAnsi(lines.get(i)).length(),
                        "Line " + i + " width drift (color=" + color + ")");
            }
        }
    }

    @Test
    void cliUpdatesScreenAfterEveryIndividualMovementStep() {
        DungeonBoard board =
                new DungeonBoard(5, 6, "StepRedraw", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Stepper");
        board.placeHero(hero, new Position(0, 0));
        board.spawnMonster(new Goblin(new Position(4, 5)));

        // Direct interactive-TTY single-key movement: D, D, D, Q
        RecordingTerminalIO recordingIo = new RecordingTerminalIO(true, "D", "D", "D", "Q");
        ConsoleRenderer renderer = new ConsoleRenderer(new AnsiPalette(false));
        AnimationDirector animations = new AnimationDirector(recordingIo, renderer, 0.0);
        GameEngine engine =
                new GameEngine(
                        recordingIo,
                        new FixedDiceRoller().defaultD6(4),
                        renderer,
                        animations);

        QuestResult result = engine.playQuest(board);
        assertEquals(QuestResult.QUIT, result);
        assertEquals(new Position(0, 3), hero.getPosition());

        // Verify distinct rendered frames show @H progressing (0,0) -> (0,1) -> (0,2) -> (0,3)
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,0)")));
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,1)")));
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,2)")));
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,3)")));
    }

    @Test
    void lineModeChainedMovementAlsoRedrawsAfterEveryStep() {
        DungeonBoard board =
                new DungeonBoard(5, 6, "LineStepRedraw", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Chainer");
        board.placeHero(hero, new Position(0, 0));
        board.spawnMonster(new Goblin(new Position(4, 5)));

        RecordingTerminalIO recordingIo = new RecordingTerminalIO(false, "M", "dddp", "Q");
        ConsoleRenderer renderer = new ConsoleRenderer(new AnsiPalette(false));
        AnimationDirector animations = new AnimationDirector(recordingIo, renderer, 0.0);
        GameEngine engine =
                new GameEngine(
                        recordingIo,
                        new FixedDiceRoller().defaultD6(4),
                        renderer,
                        animations);

        engine.playQuest(board);
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,1)")));
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,2)")));
        assertTrue(recordingIo.renderedFrames.stream().anyMatch(f -> f.contains("@ (0,3)")));
    }

    @Test
    void monsterActionObserverReceivesStepAndAttackCallbacks() {
        DungeonBoard board =
                new DungeonBoard(4, 6, "ObserverTest", "Test", QuestObjective.CLEAR_ALL_MONSTERS);
        Barbarian hero = new Barbarian("Target");
        board.placeHero(hero, new Position(0, 0));
        Goblin goblin = new Goblin(new Position(0, 3));
        goblin.setAlerted(true);
        board.spawnMonster(goblin);

        List<Position> steppedTo = new ArrayList<>();
        List<Position> actedAt = new ArrayList<>();
        MonsterActionObserver observer =
                new MonsterActionObserver() {
                    @Override
                    public void onMonsterStepped(Monster monster, Position from, Position to) {
                        steppedTo.add(to);
                    }

                    @Override
                    public void onMonsterActed(Monster monster, Position targetPos, List<String> logs) {
                        actedAt.add(targetPos);
                    }
                };

        goblin.takeTurn(
                board, hero, new FixedDiceRoller().defaultFace(CombatDieFace.WHITE_SHIELD), observer);
        assertTrue(steppedTo.size() >= 2, "Expected >=2 observed goblin steps, got " + steppedTo);
        assertEquals(List.of(new Position(0, 0)), actedAt);
    }

    @Test
    void quest1TurnOneStartsCalmWithNoPrematurelyAlertedMonsters() {
        Barbarian hero = new Barbarian("Scout");
        DungeonBoard board = CampaignFactory.createQuest1TheTrial(hero);
        assertTrue(
                board.getVisibleAliveMonsters().isEmpty(),
                "No monsters should start already visible/alerted on Turn 1 at (0,0)");
        assertTrue(
                board.getAliveMonsters().stream().noneMatch(Monster::isAlerted),
                "All monsters should remain asleep until spotted in torchlight");
    }

    @Test
    void polymorphicSpellVisualTypesAndPropDisarmHooksWorkWithoutInstanceof() throws Exception {
        assertEquals(SpellVisualType.FIREBALL, new Fireball().getVisualType());
        assertEquals(SpellVisualType.ARCANE_BOLT, new MagicMissile().getVisualType());
        assertEquals(SpellVisualType.FROST_BOLT, new Tempest().getVisualType());
        assertEquals(SpellVisualType.TELEPORT, new Teleport().getVisualType());
        assertEquals(SpellVisualType.SELF_LIGHT, new SimpleHeal().getVisualType());

        PropEntity exit = new StairsExit(new Position(0, 1));
        assertTrue(exit.isExitStairs());
        assertFalse(exit.isRevealedActiveHazard());
        assertTrue(exit.tryDisarm(new Dwarf("Thorin"), new FixedDiceRoller()).isEmpty());

        Trap trap = new Trap(new Position(0, 2), TrapType.SPEAR);
        assertFalse(trap.isRevealedActiveHazard());
        trap.reveal();
        assertTrue(trap.isRevealedActiveHazard());
        Dwarf dwarf = new Dwarf("Thorin");
        assertTrue(trap.tryDisarm(dwarf, new FixedDiceRoller().withD6(4)).isPresent());
        assertFalse(trap.isRevealedActiveHazard());
    }

    private static final class RecordingTerminalIO implements TerminalIO {
        private final boolean tty;
        private final Queue<String> inputs = new ArrayDeque<>();
        private final List<String> renderedFrames = new ArrayList<>();

        private RecordingTerminalIO(boolean tty, String... commands) {
            this.tty = tty;
            this.inputs.addAll(List.of(commands));
        }

        @Override
        public boolean isInteractiveTty() {
            return tty;
        }

        @Override
        public void renderScreen(String fullFrame) {
            renderedFrames.add(fullFrame);
        }

        @Override
        public void printBlock(String text) {
            renderedFrames.add(text);
        }

        @Override
        public String readCommand(String prompt) {
            return inputs.poll();
        }

        @Override
        public String readLine(String prompt, String defaultValue) {
            String next = inputs.poll();
            return (next == null || next.isBlank()) ? defaultValue : next;
        }

        @Override
        public void pauseMillis(int millis) {}

        @Override
        public void close() {}
    }
}
