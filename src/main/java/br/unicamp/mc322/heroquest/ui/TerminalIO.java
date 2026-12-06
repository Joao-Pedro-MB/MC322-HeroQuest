package br.unicamp.mc322.heroquest.ui;

/**
 * Seam abstracting terminal screen presentation and input reading so the game engine runs
 * seamlessly on an interactive raw-keypress alternate-screen TTY ({@link InteractiveTtyIO})
 * as well as piped streams and JUnit 5 tests ({@link LineStreamIO}).
 */
public interface TerminalIO extends AutoCloseable {

    boolean isInteractiveTty();

    void renderScreen(String fullFrame);

    void printBlock(String text);

    /**
     * Reads a single command token (single keypress in TTY mode, or one line in stream mode).
     * Returns {@code null} on EOF.
     */
    String readCommand(String prompt);

    /**
     * Reads a free-text line (e.g., Hero name or coordinates in line mode).
     * Returns {@code null} on EOF.
     */
    String readLine(String prompt, String defaultValue);

    void pauseMillis(int millis);

    @Override
    void close();
}
