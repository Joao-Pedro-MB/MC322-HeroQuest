package br.unicamp.mc322.heroquest.ui;

import java.util.regex.Pattern;

/**
 * ANSI terminal color palette with clean opt-out via {@code --no-color} or {@code NO_COLOR}.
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
}
