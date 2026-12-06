package br.unicamp.mc322.heroquest.ui;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Interactive POSIX TTY adapter using the ANSI alternate screen buffer ({@code \033[?1049h}),
 * hidden cursor, zero-flicker home-cursor repainting ({@code \033[H}), and raw single-keypress
 * reading ({@code W/A/S/D} and Arrow Keys without pressing Enter).
 * Always restores terminal state on {@link #close()} and JVM shutdown.
 */
public final class InteractiveTtyIO implements TerminalIO {

    private static final String ALT_SCREEN_ENTER = "\u001B[?1049h\u001B[?25l\u001B[2J\u001B[H";
    private static final String ALT_SCREEN_EXIT = "\u001B[0m\u001B[?25h\u001B[?1049l";
    private static final File TTY_FILE = new File("/dev/tty");

    private final InputStream input;
    private final boolean ownsInputStream;
    private final PrintWriter output;
    private final String savedSttyState;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Thread shutdownHook;

    public static boolean isTtyAvailable() {
        String term = System.getenv("TERM");
        return System.console() != null
                && term != null
                && !term.isBlank()
                && !"dumb".equalsIgnoreCase(term)
                && Files.isReadable(Path.of("/dev/tty"));
    }

    public static InteractiveTtyIO openDefault(PrintWriter output) throws IOException {
        FileInputStream ttyIn = new FileInputStream(TTY_FILE);
        try {
            return new InteractiveTtyIO(ttyIn, true, output);
        } catch (IOException ex) {
            try {
                ttyIn.close();
            } catch (IOException ignored) {
                // ignore secondary close error
            }
            throw ex;
        }
    }

    public InteractiveTtyIO(InputStream input, PrintWriter output) throws IOException {
        this(input, false, output);
    }

    private InteractiveTtyIO(InputStream input, boolean ownsInputStream, PrintWriter output)
            throws IOException {
        this.input = input;
        this.ownsInputStream = ownsInputStream;
        this.output = output;
        this.savedSttyState = runSttyCapture("-g").trim();
        runStty("-icanon", "min", "1", "-echo");
        this.shutdownHook = new Thread(this::restoreTerminal, "heroquest-tty-restore");
        Runtime.getRuntime().addShutdownHook(this.shutdownHook);
        output.print(ALT_SCREEN_ENTER);
        output.flush();
    }

    @Override
    public boolean isInteractiveTty() {
        return true;
    }

    @Override
    public void renderScreen(String fullFrame) {
        StringBuilder buf = new StringBuilder(fullFrame.length() + 256);
        buf.append("\u001B[H");
        String[] lines = fullFrame.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            buf.append(lines[i]).append("\u001B[K");
            if (i < lines.length - 1) {
                buf.append('\n');
            }
        }
        buf.append("\u001B[J");
        output.print(buf);
        output.flush();
    }

    @Override
    public void printBlock(String text) {
        output.print("\n" + text + "\u001B[K\n");
        output.flush();
    }

    @Override
    public String readCommand(String prompt) {
        output.print(prompt + "\u001B[K");
        output.flush();
        try {
            int ch = input.read();
            if (ch == -1 || ch == 3 || ch == 4) {
                return "Q";
            }
            if (ch == 27) {
                return decodeEscapeSequence();
            }
            if (ch == ' ') {
                return "SPACE";
            }
            if (ch == '\r' || ch == '\n') {
                return "ENTER";
            }
            return String.valueOf((char) ch);
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public String readLine(String prompt, String defaultValue) {
        output.print("\u001B[?25h" + prompt + "\u001B[K");
        output.flush();
        StringBuilder sb = new StringBuilder();
        try {
            while (true) {
                int ch = input.read();
                if (ch == -1 || ch == 3 || ch == 4) {
                    return null;
                }
                if (ch == '\r' || ch == '\n') {
                    output.print("\u001B[?25l\n");
                    output.flush();
                    String result = sb.toString().trim();
                    return result.isEmpty() ? defaultValue : result;
                }
                if (ch == 127 || ch == 8) {
                    if (!sb.isEmpty()) {
                        sb.deleteCharAt(sb.length() - 1);
                        output.print("\b \b");
                        output.flush();
                    }
                } else if (ch >= 32 && ch < 127 && sb.length() < 32) {
                    sb.append((char) ch);
                    output.print((char) ch);
                    output.flush();
                }
            }
        } catch (IOException e) {
            return null;
        } finally {
            output.print("\u001B[?25l");
            output.flush();
        }
    }

    @Override
    public void pauseMillis(int millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        restoreTerminal();
        try {
            Runtime.getRuntime().removeShutdownHook(shutdownHook);
        } catch (IllegalStateException ignored) {
            // JVM already shutting down
        }
    }

    private void restoreTerminal() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (!savedSttyState.isBlank()) {
                runStty(savedSttyState);
            }
        } catch (IOException ignored) {
            // Best-effort restore
        }
        if (ownsInputStream) {
            try {
                input.close();
            } catch (IOException ignored) {
                // Best-effort close
            }
        }
        output.print(ALT_SCREEN_EXIT);
        output.flush();
    }

    private String decodeEscapeSequence() throws IOException {
        if (!waitForByte(20)) {
            return "CANCEL";
        }
        int next = input.read();
        if ((next == '[' || next == 'O') && waitForByte(20)) {
            int code = input.read();
            return switch (code) {
                case 'A' -> "W";
                case 'B' -> "S";
                case 'C' -> "D";
                case 'D' -> "A";
                default -> "CANCEL";
            };
        }
        return "CANCEL";
    }

    private boolean waitForByte(int timeoutMs) throws IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (input.available() == 0 && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return input.available() > 0;
    }

    private static void runStty(String... args) throws IOException {
        String[] cmd = new String[args.length + 1];
        cmd[0] = "stty";
        System.arraycopy(args, 0, cmd, 1, args.length);
        Process p = new ProcessBuilder(cmd).redirectInput(TTY_FILE).start();
        try {
            int exit = p.waitFor();
            if (exit != 0) {
                throw new IOException("stty exited with code " + exit);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted running stty", e);
        }
    }

    private static String runSttyCapture(String arg) throws IOException {
        Process p = new ProcessBuilder("stty", arg).redirectInput(TTY_FILE).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            int exit = p.waitFor();
            if (exit != 0) {
                throw new IOException("stty " + arg + " failed with exit code " + exit);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted capturing stty state", e);
        }
        return out;
    }
}
