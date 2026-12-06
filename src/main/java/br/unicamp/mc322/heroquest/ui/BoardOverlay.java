package br.unicamp.mc322.heroquest.ui;

import br.unicamp.mc322.heroquest.model.Position;
import java.util.Map;

/**
 * Immutable ephemeral visual overlay applied on top of {@link ConsoleRenderer} frames
 * for projectiles, spell explosions, weapon slashes, search ripples, and torch flicker.
 */
public record BoardOverlay(
        Map<Position, OverlayToken> tokens, String transientDiceBanner, int torchFlickerPhase) {

    private static final BoardOverlay EMPTY = new BoardOverlay(Map.of(), "", 0);

    public BoardOverlay {
        tokens = Map.copyOf(tokens);
        transientDiceBanner = (transientDiceBanner == null) ? "" : transientDiceBanner;
    }

    public static BoardOverlay empty() {
        return EMPTY;
    }

    public static BoardOverlay withFlicker(int flickerPhase) {
        return new BoardOverlay(Map.of(), "", flickerPhase);
    }

    public static BoardOverlay ofTokens(Map<Position, OverlayToken> tokens, int flickerPhase) {
        return new BoardOverlay(tokens, "", flickerPhase);
    }

    public static BoardOverlay ofDiceBanner(String diceBanner, int flickerPhase) {
        return new BoardOverlay(Map.of(), diceBanner, flickerPhase);
    }
}
