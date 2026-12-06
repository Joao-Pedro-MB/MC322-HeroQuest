package br.unicamp.mc322.heroquest.ui;

import java.util.Objects;

/**
 * Ephemeral 2-character TrueColor glyph painted over a board cell during animations or targeting.
 */
public record OverlayToken(
        String glyph, int fgR, int fgG, int fgB, int bgR, int bgG, int bgB) {

    public OverlayToken {
        Objects.requireNonNull(glyph, "glyph must not be null");
        if (glyph.length() != 2) {
            throw new IllegalArgumentException(
                    "OverlayToken glyph must be strictly 2 single-width characters, got: '"
                            + glyph
                            + "'");
        }
    }
}
