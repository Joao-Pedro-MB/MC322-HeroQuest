package br.unicamp.mc322.heroquest;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.dice.RandomDiceRoller;
import br.unicamp.mc322.heroquest.engine.DemoAgent;
import br.unicamp.mc322.heroquest.engine.GameEngine;
import br.unicamp.mc322.heroquest.entity.hero.HeroArchetype;
import br.unicamp.mc322.heroquest.ui.AnimationDirector;
import br.unicamp.mc322.heroquest.ui.AnsiPalette;
import br.unicamp.mc322.heroquest.ui.ConsoleRenderer;
import br.unicamp.mc322.heroquest.ui.InteractiveTtyIO;
import br.unicamp.mc322.heroquest.ui.LineStreamIO;
import br.unicamp.mc322.heroquest.ui.TerminalIO;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * CLI entrypoint for MC322 HeroQuest (v2.1).
 * Automatically uses the raw-keypress alternate-screen TUI on interactive terminals, with seamless
 * fallback to line-buffered streams for pipes, CI, and {@code --line-mode}.
 */
public final class HeroQuestApp {

    private HeroQuestApp() {}

    public static void main(String[] args) {
        boolean demoMode = false;
        boolean noColor = System.getenv("NO_COLOR") != null;
        boolean lineMode = false;
        boolean fastAnimations = false;
        Long seed = null;
        HeroArchetype demoHero = HeroArchetype.BARBARIAN;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    printUsage();
                    return;
                }
                case "--demo" -> demoMode = true;
                case "--no-color" -> noColor = true;
                case "--line-mode" -> lineMode = true;
                case "--fast" -> fastAnimations = true;
                case "--seed" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("Error: --seed requires a numeric argument.");
                        System.exit(1);
                    }
                    seed = Long.parseLong(args[++i]);
                }
                case "--hero" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("Error: --hero requires barbarian|dwarf|elf|wizard.");
                        System.exit(1);
                    }
                    demoHero = parseArchetype(args[++i]);
                }
                default -> {
                    System.err.println("Unknown option: " + args[i]);
                    printUsage();
                    System.exit(1);
                }
            }
        }

        DiceRoller dice = (seed != null) ? new RandomDiceRoller(seed) : new RandomDiceRoller();
        AnsiPalette palette = new AnsiPalette(!noColor);
        ConsoleRenderer renderer = new ConsoleRenderer(palette);
        PrintWriter out = new PrintWriter(System.out, true, StandardCharsets.UTF_8);

        String finalSummary = "";
        try (TerminalIO io = createTerminalIO(lineMode || noColor, out)) {
            double speed = io.isInteractiveTty() ? (fastAnimations ? 0.5 : 1.0) : 0.0;
            AnimationDirector animations = new AnimationDirector(io, renderer, speed);
            if (demoMode) {
                DemoAgent agent = new DemoAgent(dice, renderer, io, animations);
                agent.runDemo(demoHero);
                finalSummary = agent.getLastOutcomeBanner();
            } else {
                GameEngine engine = new GameEngine(io, dice, renderer, animations);
                engine.runInteractiveSession();
                finalSummary = engine.getLastOutcomeBanner();
            }
        }
        if (finalSummary != null && !finalSummary.isBlank() && InteractiveTtyIO.isTtyAvailable()) {
            out.println(finalSummary);
            out.flush();
        }
    }

    private static TerminalIO createTerminalIO(boolean forceLineMode, PrintWriter out) {
        if (!forceLineMode && InteractiveTtyIO.isTtyAvailable()) {
            try {
                return InteractiveTtyIO.openDefault(out);
            } catch (IOException ignored) {
                // Gracefully fall back to line stream mode if stty fails
            }
        }
        BufferedReader in =
                new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        return new LineStreamIO(in, out);
    }

    private static HeroArchetype parseArchetype(String raw) {
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "barbarian", "barbaro" -> HeroArchetype.BARBARIAN;
            case "dwarf", "anao" -> HeroArchetype.DWARF;
            case "elf", "elfo" -> HeroArchetype.ELF;
            case "wizard", "feiticeiro", "mage" -> HeroArchetype.WIZARD;
            default -> throw new IllegalArgumentException(
                    "Unknown hero class: " + raw + " (expected barbarian|dwarf|elf|wizard)");
        };
    }

    private static void printUsage() {
        System.out.println("MC322 HeroQuest CLI v2.1.0 -- Real-Time Torchlight Dungeon Crawler in Java 21");
        System.out.println();
        System.out.println("Usage:");
        System.out.println("  java -jar target/heroquest.jar [options]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --demo                   Run an autonomous AI Hero through Quest 1");
        System.out.println("  --seed <long>            Use a reproducible RNG seed");
        System.out.println("  --hero <class>           Hero class for --demo (barbarian|dwarf|elf|wizard)");
        System.out.println("  --fast                   Double animation speed in interactive TUI mode");
        System.out.println("  --line-mode              Use line-buffered input instead of raw keypress TUI");
        System.out.println("  --no-color               Disable ANSI/TrueColor output");
        System.out.println("  -h, --help               Show this help message");
    }
}
