package br.unicamp.mc322.heroquest.ui;

import java.util.regex.Pattern;

/**
 * ANSI and 24-bit TrueColor terminal palette with clean opt-out via {@code --no-color} or {@code NO_COLOR}.
 */
public final class AnsiPalette {

    private static final Pattern ANSI_REGEX = Pattern.compile("\\u001B\\[[;\\d]*m");

    private final boolean enabled;

    public AnsiPalette(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String wrap(String code, String text) {
        if (!enabled) {
            return text;
        }
        return code + text + "\u001B[0m";
    }

    /**
     * Styles {@code text} using 24-bit TrueColor foreground RGB.
     */
    public String rgb(int r, int g, int b, String text) {
        if (!enabled) {
            return text;
        }
        return "\u001B[38;2;" + clamp(r) + ";" + clamp(g) + ";" + clamp(b) + "m" + text + "\u001B[0m";
    }

    /**
     * Styles {@code text} using 24-bit TrueColor foreground + background RGB and optional bold weight.
     */
    public String rgbCell(
            int fgR, int fgG, int fgB, int bgR, int bgG, int bgB, boolean bold, String text) {
        if (!enabled) {
            return text;
        }
        String prefix = bold ? "\u001B[1;38;2;" : "\u001B[38;2;";
        return prefix
                + clamp(fgR)
                + ";"
                + clamp(fgG)
                + ";"
                + clamp(fgB)
                + ";48;2;"
                + clamp(bgR)
                + ";"
                + clamp(bgG)
                + ";"
                + clamp(bgB)
                + "m"
                + text
                + "\u001B[0m";
    }

    public String boldCyan(String text) {
        return wrap("\u001B[1;96m", text);
    }

    public String boldYellow(String text) {
        return wrap("\u001B[1;93m", text);
    }

    public String boldRed(String text) {
        return wrap("\u001B[1;91m", text);
    }

    public String boldGreen(String text) {
        return wrap("\u001B[1;92m", text);
    }

    public String boldMagenta(String text) {
        return wrap("\u001B[1;95m", text);
    }

    public String boldWhite(String text) {
        return wrap("\u001B[1;97m", text);
    }

    public String green(String text) {
        return wrap("\u001B[32m", text);
    }

    public String yellow(String text) {
        return wrap("\u001B[33m", text);
    }

    public String red(String text) {
        return wrap("\u001B[31m", text);
    }

    public String cyan(String text) {
        return wrap("\u001B[36m", text);
    }

    public String dim(String text) {
        return wrap("\u001B[2;37m", text);
    }

    public String darkGray(String text) {
        return wrap("\u001B[90m", text);
    }

    public static String stripAnsi(String input) {
        return ANSI_REGEX.matcher(input).replaceAll("");
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }
}
