package br.unicamp.mc322.heroquest.ui;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import br.unicamp.mc322.heroquest.spell.SpellVisualType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates snappy, non-blocking-feel CLI visual effects (dice tumbles, weapon arcs,
 * projectiles, Fireball explosions, arcane bolts, search ripples, and visible monster steps)
 * over {@link TerminalIO} without leaking any timing or rendering concerns into domain classes.
 */
public final class AnimationDirector {

    private static final String[] D6_FACES = {"[1]", "[2]", "[3]", "[4]", "[5]", "[6]"};

    private final TerminalIO io;
    private final ConsoleRenderer renderer;
    private final double speedScale;
    private int flickerTick;

    public AnimationDirector(TerminalIO io, ConsoleRenderer renderer, double speedScale) {
        this.io = io;
        this.renderer = renderer;
        this.speedScale = Math.max(0.0, speedScale);
    }

    public int nextFlickerPhase() {
        return flickerTick++;
    }

    public boolean animationsEnabled() {
        return io.isInteractiveTty() && speedScale > 0.0;
    }

    public void renderSteadyFrame(DungeonBoard board, HudState hud, List<String> logs) {
        BoardOverlay overlay = BoardOverlay.withFlicker(nextFlickerPhase());
        String frame =
                renderer.renderFrame(board, hud, logs, overlay)
                        + renderer.renderActionBar(board.getHero(), io.isInteractiveTty());
        io.renderScreen(frame);
    }

    public void animateMovementRoll(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            List<Integer> finalRolls,
            int bonus) {
        if (!animationsEnabled()) {
            return;
        }
        for (int frame = 0; frame < 4; frame++) {
            StringBuilder diceText = new StringBuilder("Rolling 2d6... ");
            for (int d = 0; d < finalRolls.size(); d++) {
                diceText.append(D6_FACES[(frame * 3 + d * 2) % 6]).append(' ');
            }
            BoardOverlay overlay = BoardOverlay.ofDiceBanner(diceText.toString(), nextFlickerPhase());
            io.renderScreen(renderer.renderFrame(board, hud, logs, overlay));
            pause(35);
        }
        String settled =
                "Movement Roll: "
                        + finalRolls
                        + (bonus > 0 ? " +" + bonus + " Grace" : "")
                        + " -> "
                        + (finalRolls.stream().mapToInt(Integer::intValue).sum() + bonus)
                        + " steps";
        io.renderScreen(
                renderer.renderFrame(
                        board, hud, logs, BoardOverlay.ofDiceBanner(settled, nextFlickerPhase())));
        pause(65);
    }

    public void animateMeleeStrike(
            DungeonBoard board, HudState hud, List<String> logs, Position target) {
        if (!animationsEnabled() || !board.isInBounds(target)) {
            return;
        }
        paintTokens(
                board,
                hud,
                logs,
                Map.of(target, new OverlayToken("//", 255, 230, 120, 130, 28, 28)),
                45);
        paintTokens(
                board,
                hud,
                logs,
                Map.of(target, new OverlayToken("**", 255, 100, 80, 165, 22, 22)),
                55);
    }

    public void animateWhirlwind(
            DungeonBoard board, HudState hud, List<String> logs, Position center) {
        if (!animationsEnabled()) {
            return;
        }
        String[] glyphs = {"//", "--", "\\\\", "||"};
        for (int i = 0; i < glyphs.length; i++) {
            Map<Position, OverlayToken> ring = new HashMap<>();
            for (Direction d : Direction.values()) {
                Position p = center.translate(d);
                if (board.isInBounds(p) && !board.getEdge(center, d).blocksMovement(false)) {
                    ring.put(p, new OverlayToken(glyphs[i], 255, 215, 70, 135, 32, 24));
                }
            }
            paintTokens(board, hud, logs, ring, 45);
        }
    }

    public void animateProjectile(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Position from,
            Position to,
            String glyph,
            int fgR,
            int fgG,
            int fgB) {
        if (!animationsEnabled()) {
            return;
        }
        List<Position> ray = board.traceRayPositions(from, to);
        for (Position p : ray) {
            paintTokens(
                    board,
                    hud,
                    logs,
                    Map.of(p, new OverlayToken(glyph, fgR, fgG, fgB, 55, 35, 20)),
                    35);
        }
        paintTokens(
                board,
                hud,
                logs,
                Map.of(to, new OverlayToken("**", 255, 240, 160, 160, 40, 25)),
                55);
    }

    public void animateFireball(
            DungeonBoard board, HudState hud, List<String> logs, Position from, Position target) {
        if (!animationsEnabled()) {
            return;
        }
        List<Position> ray = board.traceRayPositions(from, target);
        for (Position p : ray) {
            paintTokens(
                    board,
                    hud,
                    logs,
                    Map.of(p, new OverlayToken("@@", 255, 190, 50, 140, 45, 12)),
                    35);
        }
        Map<Position, OverlayToken> blast = new HashMap<>();
        blast.put(target, new OverlayToken("**", 255, 245, 160, 210, 60, 18));
        for (Direction d : Direction.values()) {
            Position adj = target.translate(d);
            if (board.isInBounds(adj) && !board.getEdge(target, d).blocksMovement(false)) {
                blast.put(adj, new OverlayToken("##", 255, 145, 40, 150, 35, 12));
            }
        }
        paintTokens(board, hud, logs, blast, 65);
        Map<Position, OverlayToken> embers = new HashMap<>();
        for (Position p : blast.keySet()) {
            embers.put(p, new OverlayToken("::", 255, 120, 40, 95, 28, 14));
        }
        paintTokens(board, hud, logs, embers, 55);
    }

    public void animateArcaneBolt(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Position from,
            Position target,
            boolean frostCyan) {
        if (!animationsEnabled()) {
            return;
        }
        int r = frostCyan ? 100 : 230;
        int g = frostCyan ? 235 : 120;
        int b = 255;
        int bgR = frostCyan ? 20 : 85;
        int bgG = frostCyan ? 75 : 24;
        int bgB = frostCyan ? 115 : 115;

        for (Position p : board.traceRayPositions(from, target)) {
            paintTokens(board, hud, logs, Map.of(p, new OverlayToken("~~", r, g, b, bgR, bgG, bgB)), 35);
        }
        paintTokens(
                board,
                hud,
                logs,
                Map.of(target, new OverlayToken("**", 255, 255, 255, bgR + 40, bgG + 30, bgB + 25)),
                60);
    }

    public void animateTeleport(
            DungeonBoard board, HudState hud, List<String> logs, Position from, Position to) {
        if (!animationsEnabled()) {
            return;
        }
        paintTokens(
                board,
                hud,
                logs,
                Map.of(
                        from, new OverlayToken("<>", 80, 235, 255, 22, 82, 110),
                        to, new OverlayToken("<>", 80, 235, 255, 22, 82, 110)),
                70);
    }

    public void animateSpell(
            SpellVisualType visualType,
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Position origin,
            Position targetPos) {
        if (!animationsEnabled() || visualType == null) {
            return;
        }
        switch (visualType) {
            case FIREBALL -> {
                if (targetPos != null) {
                    animateFireball(board, hud, logs, origin, targetPos);
                }
            }
            case FROST_BOLT -> {
                if (targetPos != null) {
                    animateArcaneBolt(board, hud, logs, origin, targetPos, true);
                }
            }
            case ARCANE_BOLT -> {
                if (targetPos != null) {
                    animateArcaneBolt(board, hud, logs, origin, targetPos, false);
                }
            }
            case TELEPORT -> {
                if (targetPos != null) {
                    animateTeleport(board, hud, logs, origin, targetPos);
                }
            }
            case SELF_LIGHT ->
                    paintTokens(
                            board,
                            hud,
                            logs,
                            Map.of(origin, new OverlayToken("++", 110, 255, 180, 20, 95, 58)),
                            70);
        }
    }

    public void animateSearchPulse(
            DungeonBoard board, HudState hud, List<String> logs, Position center) {
        if (!animationsEnabled()) {
            return;
        }
        for (int ring = 1; ring <= 3; ring++) {
            Map<Position, OverlayToken> wave = new HashMap<>();
            for (int r = Math.max(0, center.row() - ring);
                    r <= Math.min(board.getRows() - 1, center.row() + ring);
                    r++) {
                for (int c = Math.max(0, center.col() - ring);
                        c <= Math.min(board.getCols() - 1, center.col() + ring);
                        c++) {
                    Position p = new Position(r, c);
                    if (center.manhattanDistanceTo(p) == ring
                            && board.getVisibility(p) == Visibility.VISIBLE) {
                        wave.put(p, new OverlayToken("..", 255, 225, 110, 74, 58, 20));
                    }
                }
            }
            if (!wave.isEmpty()) {
                paintTokens(board, hud, logs, wave, 45);
            }
        }
    }

    public void animateAttack(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Position from,
            Position target) {
        if (from.manhattanDistanceTo(target) > 1) {
            animateProjectile(board, hud, logs, from, target, ">>", 255, 220, 90);
        } else {
            animateMeleeStrike(board, hud, logs, target);
        }
    }

    public void animateClassAbility(
            HeroArchetype archetype,
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Position origin) {
        switch (archetype) {
            case BARBARIAN -> animateWhirlwind(board, hud, logs, origin);
            case ELF -> animateSearchPulse(board, hud, logs, origin);
            case DWARF, WIZARD -> animateTeleport(board, hud, logs, origin, origin);
        }
    }

    public void animateVisibleMonsterStep(
            DungeonBoard board, HudState hud, List<String> logs, Monster monster) {
        if (!animationsEnabled()) {
            return;
        }
        if (board.getVisibility(monster.getPosition()) == Visibility.VISIBLE) {
            io.renderScreen(
                    renderer.renderFrame(
                            board, hud, logs, BoardOverlay.withFlicker(nextFlickerPhase())));
            pause(65);
        }
    }

    private void paintTokens(
            DungeonBoard board,
            HudState hud,
            List<String> logs,
            Map<Position, OverlayToken> tokens,
            int ms) {
        BoardOverlay overlay = BoardOverlay.ofTokens(tokens, nextFlickerPhase());
        io.renderScreen(renderer.renderFrame(board, hud, logs, overlay));
        pause(ms);
    }

    private void pause(int baseMs) {
        int scaled = (int) Math.round(baseMs * speedScale);
        if (scaled > 0) {
            io.pauseMillis(scaled);
        }
    }
}
