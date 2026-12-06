package br.unicamp.mc322.heroquest.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Line-buffered {@link TerminalIO} adapter for piped stdin/stdout, CI runs, and JUnit 5 tests.
 */
public final class LineStreamIO implements TerminalIO {

    private final BufferedReader input;
    private final PrintWriter output;

    public LineStreamIO(BufferedReader input, PrintWriter output) {
        this.input = input;
        this.output = output;
    }

    @Override
    public boolean isInteractiveTty() {
        return false;
    }

    @Override
    public void renderScreen(String fullFrame) {
        output.println(fullFrame);
        output.flush();
    }

    @Override
    public void printBlock(String text) {
        output.println(text);
        output.flush();
    }

    @Override
    public String readCommand(String prompt) {
        output.print(prompt);
        output.flush();
        try {
            return input.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public String readLine(String prompt, String defaultValue) {
        String raw = readCommand(prompt);
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? defaultValue : trimmed;
    }

    @Override
    public void pauseMillis(int millis) {
        // Non-interactive streams never stall CI or tests
    }

    @Override
    public void close() {
        output.flush();
    }
}
