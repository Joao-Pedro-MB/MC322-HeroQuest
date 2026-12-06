package br.unicamp.mc322.heroquest.ui;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.RenderStyle;
import br.unicamp.mc322.heroquest.model.Visibility;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Renders the 79-column HeroQuest dungeon grid with 24-bit TrueColor circular torchlight,
 * seamless 3-state Fog-of-War ({@code ░░} unexplored, {@code ··} memory shroud, lit torch stone),
 * polymorphic {@link RenderStyle} coloring, ephemeral {@link BoardOverlay} animations, and compact HUD.
 */
public final class ConsoleRenderer {

    private static final int[] FOG_UNEXPLORED_BG = {9, 13, 22};
    private static final int[] FOG_UNEXPLORED_FG = {38, 50, 72};
    private static final int[] FOG_EXPLORED_BG = {15, 23, 42};
    private static final int[] FOG_EXPLORED_WALL = {82, 99, 125};
    private static final int[] FOG_EXPLORED_FLOOR = {58, 74, 98};

    private final AnsiPalette palette;

    public ConsoleRenderer(AnsiPalette palette) {
        this.palette = palette;
    }

    public AnsiPalette getPalette() {
        return palette;
    }

    public String renderTitleBanner() {
        String border = "=".repeat(79);
        return String.join(
                "\n",
                palette.boldYellow(border),
                palette.boldCyan(
                        "   _   _ _____ ____   ___   ___  _   _ _____ ____ _____    ____ _     ___ "),
                palette.boldCyan(
                        "  | | | | ____|  _ \\ / _ \\ / _ \\| | | | ____/ ___|_   _|  / ___| |   |_ _|"),
                palette.boldCyan(
                        "  | |_| |  _| | |_) | | | | | | | | | |  _| \\___ \\ | |   | |   | |    | | "),
                palette.boldCyan(
                        "  |  _  | |___|  _ <| |_| | |_| | |_| | |___ ___) || |   | |___| |___ | | "),
                palette.boldCyan(
                        "  |_| |_|_____|_| \\_\\\\___/ \\__\\_\\\\___/|_____|____/ |_|    \\____|_____|___|"),
                palette.dim(
                        "     UNICAMP MC322 Edition (v2.1) -- Real-Time Torchlight & Fog-of-War CLI"),
                palette.boldYellow(border));
    }

    public List<String> renderBoardLines(DungeonBoard board) {
        return renderBoardLines(board, BoardOverlay.empty());
    }

    /**
     * Renders the dungeon board as exact-width lines ({@code 1 + cols * 3} visible chars each).
     * For the classic 26-column board, every line is strictly 79 visible columns wide.
     */
    public List<String> renderBoardLines(DungeonBoard board, BoardOverlay overlay) {
        int rows = board.getRows();
        int cols = board.getCols();
        List<String> lines = new ArrayList<>(rows * 2 + 1);

        // Top outer wall
        StringBuilder top = new StringBuilder();
        top.append(renderOuterBorderSegment("╔"));
        for (int c = 0; c < cols; c++) {
            top.append(renderOuterBorderSegment("══"));
            top.append(renderOuterBorderSegment(c == cols - 1 ? "╗" : "═"));
        }
        lines.add(top.toString());

        for (int r = 0; r < rows; r++) {
            StringBuilder cellLine = new StringBuilder();
            cellLine.append(renderOuterBorderSegment("║"));
            for (int c = 0; c < cols; c++) {
                Position pos = new Position(r, c);
                cellLine.append(renderCellToken(board, pos, overlay));
                if (c == cols - 1) {
                    cellLine.append(renderOuterBorderSegment("║"));
                } else {
                    cellLine.append(renderVerticalEdge(board, pos, overlay.torchFlickerPhase()));
                }
            }
            lines.add(cellLine.toString());

            StringBuilder sep = new StringBuilder();
            if (r == rows - 1) {
                sep.append(renderOuterBorderSegment("╚"));
                for (int c = 0; c < cols; c++) {
                    sep.append(renderOuterBorderSegment("══"));
                    sep.append(renderOuterBorderSegment(c == cols - 1 ? "╝" : "═"));
                }
            } else {
                sep.append(renderOuterBorderSegment("║"));
                for (int c = 0; c < cols; c++) {
                    Position pos = new Position(r, c);
                    sep.append(renderHorizontalEdge(board, pos, overlay.torchFlickerPhase()));
                    if (c == cols - 1) {
                        sep.append(renderOuterBorderSegment("║"));
                    } else {
                        sep.append(renderJunction(board, r, c, overlay.torchFlickerPhase()));
                    }
                }
            }
            lines.add(sep.toString());
        }
        return lines;
    }

    public String renderFrame(
            DungeonBoard board,
            int turnNumber,
            boolean movementDone,
            boolean actionDone,
            List<String> recentLogs) {
        return renderFrame(
                board,
                HudState.simple(turnNumber, movementDone, actionDone),
                recentLogs,
                BoardOverlay.empty());
    }

    public String renderFrame(
            DungeonBoard board, HudState hud, List<String> recentLogs, BoardOverlay overlay) {
        StringBuilder sb = new StringBuilder(4096);
        Hero hero = board.getHero();

        sb.append(palette.boldYellow("=".repeat(79))).append('\n');
        sb.append(
                        palette.boldWhite(
                                String.format(
                                        " %-42s  Turn %-4d  Monsters Left: %-2d",
                                        board.getQuestTitle(),
                                        hud.turnNumber(),
                                        board.getAliveMonsters().size())))
                .append('\n');
        sb.append(palette.dim(" Goal: " + board.describeObjectiveProgress())).append('\n');

        for (String line : renderBoardLines(board, overlay)) {
            sb.append(line).append('\n');
        }

        sb.append(renderHeroHud(hero, hud, overlay));
        sb.append(renderVisibleThreats(board));
        sb.append(renderLogSection(recentLogs));
        return sb.toString();
    }

    public String renderHeroHud(Hero hero, HudState hud, BoardOverlay overlay) {
        String hpBar = buildBar(hero.getCurrentHp(), hero.getMaxHp(), 8, true);
        String weaponStr = formatWeapons(hero);
        String armorStr =
                hero.getEquippedArmor()
                        .map(a -> a.getName() + " " + a.formatStats())
                        .orElse("None");

        String moveTag;
        if (!hud.movementRolled()) {
            moveTag = palette.boldGreen("Move:READY (WASD/Arrows)");
        } else if (hud.stepsRemaining() > 0) {
            moveTag =
                    palette.boldYellow(
                            "Steps:"
                                    + buildBar(
                                            hud.stepsRemaining(),
                                            Math.max(1, hud.maxStepsThisTurn()),
                                            6,
                                            false)
                                    + " "
                                    + hud.stepsRemaining());
        } else {
            moveTag = palette.dim("Move:DONE");
        }

        String actTag = hud.actionDone() ? palette.dim("Action:DONE") : palette.boldGreen("Action:READY");
        String skillTag =
                hero.isClassAbilityReady()
                        ? palette.boldMagenta(hero.getClassAbilityName() + ":READY")
                        : palette.dim(hero.getClassAbilityName() + ":USED");

        StringBuilder sb = new StringBuilder();
        sb.append(palette.cyan("-".repeat(79))).append('\n');
        sb.append(
                String.format(
                        " %s (%s) @ %s | HP %s %d/%d | MP %d | Gold %s%n",
                        palette.boldCyan(hero.getName()),
                        hero.getArchetypeTitle(),
                        hero.getPosition().formatCoord(),
                        hpBar,
                        hero.getCurrentHp(),
                        hero.getMaxHp(),
                        hero.getMindPoints(),
                        palette.boldYellow(hero.getGold() + "g")));
        sb.append(
                String.format(
                        " Gear: %s | Armor: %s | Spells: %d%n",
                        weaponStr, armorStr, hero.getActiveSpells().size()));
        sb.append(String.format(" %s | %s | %s", moveTag, actTag, skillTag));
        if (hero.getBonusAttackDiceBuff() > 0) {
            sb.append(" | ").append(palette.boldYellow("+" + hero.getBonusAttackDiceBuff() + " ATK"));
        }
        if (hero.getBonusDefenseDiceBuff() > 0) {
            sb.append(" | ").append(palette.boldCyan("+" + hero.getBonusDefenseDiceBuff() + " DEF"));
        }
        sb.append('\n');

        String diceLine =
                !overlay.transientDiceBanner().isBlank()
                        ? overlay.transientDiceBanner()
                        : hud.lastDiceBanner();
        if (!diceLine.isBlank()) {
            sb.append(" Dice: ").append(diceLine).append('\n');
        }
        return sb.toString();
    }

    public String renderVisibleThreats(DungeonBoard board) {
        List<Monster> visible = board.getVisibleAliveMonsters();
        if (visible.isEmpty()) {
            return "";
        }
        Hero hero = board.getHero();
        StringBuilder sb = new StringBuilder();
        sb.append(palette.boldRed(" Threats: "));
        for (int i = 0; i < visible.size(); i++) {
            Monster m = visible.get(i);
            int dist = hero.getPosition().manhattanDistanceTo(m.getPosition());
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append(
                    String.format(
                            "[%s] %s %d/%d HP @%s d=%d",
                            m.getMapToken(),
                            m.getName(),
                            m.getCurrentHp(),
                            m.getMaxHp(),
                            m.getPosition().formatCoord(),
                            dist));
        }
        sb.append('\n');
        return sb.toString();
    }

    public String renderLogSection(List<String> recentLogs) {
        StringBuilder sb = new StringBuilder();
        sb.append(palette.cyan("-".repeat(79))).append('\n');
        if (recentLogs.isEmpty()) {
            sb.append(palette.dim(" Log: Torch lit. Press W/A/S/D or Arrow Keys to explore."))
                    .append('\n');
        } else {
            int start = Math.max(0, recentLogs.size() - 5);
            for (int i = start; i < recentLogs.size(); i++) {
                sb.append(" > ").append(recentLogs.get(i)).append('\n');
            }
        }
        sb.append(palette.cyan("-".repeat(79))).append('\n');
        return sb.toString();
    }

    public String renderActionBar(Hero hero, boolean interactiveTty) {
        if (interactiveTty) {
            return String.join(
                    "\n",
                    palette.boldWhite(
                            " Move: [WASD/Arrows] | Act: [1/X]Atk [2/C]Cast [3/Z]Srch [4/T]Dsrm [5/U]Skill"),
                    palette.dim(
                            " Free: [6/I]Bag [7/F]Interact [Space/E]End Turn [H]Help [Q]Quit"));
        }
        return String.join(
                "\n",
                " Move: [M] | Act: [1/X]Atk [2/C]Cast [3/Z]Srch [4/T]Dsrm [5/U]Skill",
                " Free: [6/I]Bag [7/F]Interact [E]End Turn [H]Help [Q]Quit");
    }

    public String renderHelpAndLegend() {
        return String.join(
                "\n",
                palette.boldYellow("============== HEROQUEST LEGEND & REAL-TIME CONTROLS =============="),
                " Entities: @H Hero | GG Goblin | SK Skel | EM Mage | OR Orc | DS Boss",
                " Props:    $$ Chest | cc Open | XX Trap | ++ Shrine | >> Exit Stairs",
                " Fog/LOS:  ░░ Unexplored | ·· Explored (hides foes) | .. Torch (r=6)",
                " Terrain:  ══/║ Wall | ++/+ Closed Door (step to open) | ··/: Open",
                " Move:     WASD / Arrow Keys step live (auto-rolls 2d6 on 1st step).",
                " Actions:  [1/X]Atk [2/C]Cast [3/Z]Search [4/T]Disarm [5/U]Skill",
                " Free:     [6/I]Inventory/Potions [7/F]Interact [Space/E]End [Q]Quit",
                " Dice:     50% [SKULL] | 33.3% [H-SHIELD] | 16.7% [M-SHIELD]",
                palette.boldYellow("==================================================================="));
    }

    public String renderVictoryBanner(Hero hero, String title) {
        String border = "=".repeat(79);
        return String.join(
                "\n",
                palette.boldGreen(border),
                palette.boldGreen("   VICTORY! " + title),
                String.format(
                        "   Champion: %s (%s) | Gold: %dg | Slain: %d | Chests: %d | Traps Disarmed: %d",
                        hero.getName(),
                        hero.getArchetypeTitle(),
                        hero.getGold(),
                        hero.getMonstersSlain(),
                        hero.getChestsOpened(),
                        hero.getTrapsDisarmed()),
                palette.boldGreen(border));
    }

    public String renderDefeatBanner(Hero hero) {
        String border = "=".repeat(79);
        return String.join(
                "\n",
                palette.boldRed(border),
                palette.boldRed("   DEFEAT! " + hero.getName() + " has fallen to Zargon's legions..."),
                String.format(
                        "   Final Record -- Gold: %dg | Monsters Slain: %d | Chests Opened: %d",
                        hero.getGold(), hero.getMonstersSlain(), hero.getChestsOpened()),
                palette.boldRed(border));
    }

    private String renderOuterBorderSegment(String glyph) {
        return palette.rgbCell(148, 163, 184, 15, 23, 42, true, glyph);
    }

    private String renderCellToken(DungeonBoard board, Position pos, BoardOverlay overlay) {
        OverlayToken effect = overlay.tokens().get(pos);
        if (effect != null) {
            return palette.rgbCell(
                    effect.fgR(),
                    effect.fgG(),
                    effect.fgB(),
                    effect.bgR(),
                    effect.bgG(),
                    effect.bgB(),
                    true,
                    effect.glyph());
        }

        Visibility vis = board.getVisibility(pos);
        if (vis == Visibility.UNEXPLORED) {
            return palette.rgbCell(
                    FOG_UNEXPLORED_FG[0],
                    FOG_UNEXPLORED_FG[1],
                    FOG_UNEXPLORED_FG[2],
                    FOG_UNEXPLORED_BG[0],
                    FOG_UNEXPLORED_BG[1],
                    FOG_UNEXPLORED_BG[2],
                    false,
                    "░░");
        }

        if (vis == Visibility.EXPLORED_FOG) {
            Optional<PropEntity> prop = board.getPropAt(pos);
            if (prop.isPresent() && prop.get().isVisibleToHero()) {
                return palette.rgbCell(
                        110,
                        126,
                        152,
                        FOG_EXPLORED_BG[0],
                        FOG_EXPLORED_BG[1],
                        FOG_EXPLORED_BG[2],
                        false,
                        prop.get().getMapToken());
            }
            return palette.rgbCell(
                    FOG_EXPLORED_FLOOR[0],
                    FOG_EXPLORED_FLOOR[1],
                    FOG_EXPLORED_FLOOR[2],
                    FOG_EXPLORED_BG[0],
                    FOG_EXPLORED_BG[1],
                    FOG_EXPLORED_BG[2],
                    false,
                    "··");
        }

        int[] bg = torchBgFor(board, pos, overlay.torchFlickerPhase());
        Optional<Character> ch = board.getCharacterAt(pos);
        if (ch.isPresent()) {
            return styleEntity(ch.get().getRenderStyle(), ch.get().getMapToken(), bg);
        }
        Optional<PropEntity> prop = board.getPropAt(pos);
        if (prop.isPresent() && prop.get().isVisibleToHero()) {
            return styleEntity(prop.get().getRenderStyle(), prop.get().getMapToken(), bg);
        }
        int floorShade = board.euclideanDistanceToHero(pos) <= 2.8 ? 175 : 112;
        return palette.rgbCell(floorShade, floorShade - 15, floorShade - 35, bg[0], bg[1], bg[2], false, "..");
    }

    private String styleEntity(RenderStyle style, String token, int[] bg) {
        return switch (style) {
            case HERO -> palette.rgbCell(56, 224, 255, bg[0] + 10, bg[1] + 8, bg[2], true, token);
            case MONSTER_SKIRMISHER -> palette.rgbCell(74, 222, 128, bg[0], bg[1], bg[2], true, token);
            case MONSTER_UNDEAD -> palette.rgbCell(241, 245, 249, bg[0], bg[1], bg[2], true, token);
            case MONSTER_CASTER -> palette.rgbCell(216, 118, 255, bg[0], bg[1], bg[2], true, token);
            case MONSTER_BRUTE -> palette.rgbCell(251, 146, 60, bg[0], bg[1], bg[2], true, token);
            case MONSTER_BOSS -> palette.rgbCell(255, 85, 85, 72, 14, 18, true, token);
            case CHEST_CLOSED -> palette.rgbCell(251, 191, 36, bg[0], bg[1], bg[2], true, token);
            case TRAP_ACTIVE -> palette.rgbCell(248, 113, 113, bg[0], bg[1], bg[2], true, token);
            case SHRINE_ACTIVE -> palette.rgbCell(52, 211, 153, bg[0], bg[1], bg[2], true, token);
            case EXIT_STAIRS -> palette.rgbCell(56, 189, 248, bg[0], bg[1], bg[2], true, token);
            case PROP_DEPLETED -> palette.rgbCell(100, 116, 139, bg[0], bg[1], bg[2], false, token);
        };
    }

    private String renderVerticalEdge(DungeonBoard board, Position left, int flickerPhase) {
        Position right = left.translate(Direction.EAST);
        Visibility vL = board.getVisibility(left);
        Visibility vR = board.getVisibility(right);
        if (vL == Visibility.UNEXPLORED && vR == Visibility.UNEXPLORED) {
            return palette.rgbCell(
                    FOG_UNEXPLORED_FG[0],
                    FOG_UNEXPLORED_FG[1],
                    FOG_UNEXPLORED_FG[2],
                    FOG_UNEXPLORED_BG[0],
                    FOG_UNEXPLORED_BG[1],
                    FOG_UNEXPLORED_BG[2],
                    false,
                    "░");
        }
        boolean visible = vL == Visibility.VISIBLE || vR == Visibility.VISIBLE;
        int[] bg = visible ? edgeTorchBg(board, left, right, flickerPhase) : FOG_EXPLORED_BG;
        EdgeType edge = board.getEdge(left, Direction.EAST);
        return switch (edge) {
            case WALL ->
                    visible
                            ? palette.rgbCell(226, 232, 240, bg[0], bg[1], bg[2], true, "║")
                            : palette.rgbCell(
                                    FOG_EXPLORED_WALL[0],
                                    FOG_EXPLORED_WALL[1],
                                    FOG_EXPLORED_WALL[2],
                                    bg[0],
                                    bg[1],
                                    bg[2],
                                    false,
                                    "║");
            case CLOSED_DOOR ->
                    visible
                            ? palette.rgbCell(251, 191, 36, bg[0], bg[1], bg[2], true, "+")
                            : palette.rgbCell(180, 130, 50, bg[0], bg[1], bg[2], false, "+");
            case OPEN_DOOR ->
                    visible
                            ? palette.rgbCell(56, 189, 248, bg[0], bg[1], bg[2], false, ":")
                            : palette.rgbCell(71, 105, 135, bg[0], bg[1], bg[2], false, ":");
            case OPEN -> palette.rgbCell(bg[0], bg[1], bg[2], bg[0], bg[1], bg[2], false, " ");
        };
    }

    private String renderHorizontalEdge(DungeonBoard board, Position top, int flickerPhase) {
        Position bottom = top.translate(Direction.SOUTH);
        Visibility vT = board.getVisibility(top);
        Visibility vB = board.getVisibility(bottom);
        if (vT == Visibility.UNEXPLORED && vB == Visibility.UNEXPLORED) {
            return palette.rgbCell(
                    FOG_UNEXPLORED_FG[0],
                    FOG_UNEXPLORED_FG[1],
                    FOG_UNEXPLORED_FG[2],
                    FOG_UNEXPLORED_BG[0],
                    FOG_UNEXPLORED_BG[1],
                    FOG_UNEXPLORED_BG[2],
                    false,
                    "░░");
        }
        boolean visible = vT == Visibility.VISIBLE || vB == Visibility.VISIBLE;
        int[] bg = visible ? edgeTorchBg(board, top, bottom, flickerPhase) : FOG_EXPLORED_BG;
        EdgeType edge = board.getEdge(top, Direction.SOUTH);
        return switch (edge) {
            case WALL ->
                    visible
                            ? palette.rgbCell(226, 232, 240, bg[0], bg[1], bg[2], true, "══")
                            : palette.rgbCell(
                                    FOG_EXPLORED_WALL[0],
                                    FOG_EXPLORED_WALL[1],
                                    FOG_EXPLORED_WALL[2],
                                    bg[0],
                                    bg[1],
                                    bg[2],
                                    false,
                                    "══");
            case CLOSED_DOOR ->
                    visible
                            ? palette.rgbCell(251, 191, 36, bg[0], bg[1], bg[2], true, "++")
                            : palette.rgbCell(180, 130, 50, bg[0], bg[1], bg[2], false, "++");
            case OPEN_DOOR ->
                    visible
                            ? palette.rgbCell(56, 189, 248, bg[0], bg[1], bg[2], false, "··")
                            : palette.rgbCell(71, 105, 135, bg[0], bg[1], bg[2], false, "··");
            case OPEN -> palette.rgbCell(bg[0], bg[1], bg[2], bg[0], bg[1], bg[2], false, "  ");
        };
    }

    private String renderJunction(DungeonBoard board, int r, int c, int flickerPhase) {
        Position tl = new Position(r, c);
        Position tr = new Position(r, c + 1);
        Position bl = new Position(r + 1, c);
        Position br = new Position(r + 1, c + 1);

        boolean anySeen =
                board.getVisibility(tl) != Visibility.UNEXPLORED
                        || board.getVisibility(tr) != Visibility.UNEXPLORED
                        || board.getVisibility(bl) != Visibility.UNEXPLORED
                        || board.getVisibility(br) != Visibility.UNEXPLORED;
        if (!anySeen) {
            return palette.rgbCell(
                    FOG_UNEXPLORED_FG[0],
                    FOG_UNEXPLORED_FG[1],
                    FOG_UNEXPLORED_FG[2],
                    FOG_UNEXPLORED_BG[0],
                    FOG_UNEXPLORED_BG[1],
                    FOG_UNEXPLORED_BG[2],
                    false,
                    "░");
        }
        boolean anyVisible =
                board.getVisibility(tl) == Visibility.VISIBLE
                        || board.getVisibility(tr) == Visibility.VISIBLE
                        || board.getVisibility(bl) == Visibility.VISIBLE
                        || board.getVisibility(br) == Visibility.VISIBLE;
        int[] bg = anyVisible ? torchBgFor(board, tl, flickerPhase) : FOG_EXPLORED_BG;

        boolean hasEdge =
                board.getEdge(tl, Direction.EAST) != EdgeType.OPEN
                        || board.getEdge(tl, Direction.SOUTH) != EdgeType.OPEN
                        || board.getEdge(tr, Direction.SOUTH) != EdgeType.OPEN
                        || board.getEdge(bl, Direction.EAST) != EdgeType.OPEN;
        if (!hasEdge) {
            return palette.rgbCell(bg[0], bg[1], bg[2], bg[0], bg[1], bg[2], false, " ");
        }
        return anyVisible
                ? palette.rgbCell(203, 213, 225, bg[0], bg[1], bg[2], true, "┼")
                : palette.rgbCell(
                        FOG_EXPLORED_WALL[0],
                        FOG_EXPLORED_WALL[1],
                        FOG_EXPLORED_WALL[2],
                        bg[0],
                        bg[1],
                        bg[2],
                        false,
                        "┼");
    }

    private int[] torchBgFor(DungeonBoard board, Position pos, int flickerPhase) {
        double d = board.euclideanDistanceToHero(pos);
        int warmJitter = (flickerPhase % 2 == 0) ? 0 : 4;
        if (d <= 1.2) {
            return new int[] {56 + warmJitter, 42 + (warmJitter / 2), 16};
        }
        if (d <= 2.8) {
            return new int[] {40 + warmJitter, 30 + (warmJitter / 2), 15};
        }
        if (d <= 4.6) {
            return new int[] {27, 24, 21};
        }
        return new int[] {18, 19, 27};
    }

    private int[] edgeTorchBg(DungeonBoard board, Position a, Position b, int flickerPhase) {
        double da = board.euclideanDistanceToHero(a);
        double db = board.euclideanDistanceToHero(b);
        return da <= db
                ? torchBgFor(board, a, flickerPhase)
                : torchBgFor(board, b, flickerPhase);
    }

    private String buildBar(int current, int max, int width, boolean colorByHealth) {
        int filled = (int) Math.round((double) current / Math.max(1, max) * width);
        String bar =
                "[" + "#".repeat(Math.max(0, filled)) + "-".repeat(Math.max(0, width - filled)) + "]";
        if (!colorByHealth) {
            return bar;
        }
        if (current <= max / 3) {
            return palette.boldRed(bar);
        }
        if (current <= (max * 2) / 3) {
            return palette.boldYellow(bar);
        }
        return palette.boldGreen(bar);
    }

    private String formatWeapons(Hero hero) {
        Optional<Weapon> main = hero.getMainHand();
        Optional<Weapon> off = hero.getOffHand();
        if (main.isEmpty() && off.isEmpty()) {
            return "Unarmed";
        }
        if (main.isPresent() && off.isPresent()) {
            return main.get().getName() + " + " + off.get().getName();
        }
        Weapon w = main.orElseGet(off::orElseThrow);
        return w.getName() + " " + w.formatStats();
    }
}
