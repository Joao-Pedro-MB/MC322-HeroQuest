package br.unicamp.mc322.heroquest.ui;

import br.unicamp.mc322.heroquest.board.DungeonBoard;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.monster.DreadSorcerer;
import br.unicamp.mc322.heroquest.entity.monster.Goblin;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.monster.OrcWarrior;
import br.unicamp.mc322.heroquest.entity.monster.SkeletonMage;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.item.Armor;
import br.unicamp.mc322.heroquest.item.Weapon;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Renders the 79-column HeroQuest dungeon grid, Hero Sheet HUD, visible threats, and combat log
 * using strictly single-width box-drawing and ASCII tokens for zero column drift across terminals.
 */
public final class ConsoleRenderer {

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
                        "     UNICAMP MC322 Edition (v2.0) -- Tactical Dungeon Crawler in Java 21"),
                palette.boldYellow(border));
    }

    /**
     * Renders the dungeon board as exact-width lines ({@code 1 + cols * 3} visible chars each).
     * For the classic 26-column board, every line is strictly 79 visible columns wide.
     */
    public List<String> renderBoardLines(DungeonBoard board) {
        int rows = board.getRows();
        int cols = board.getCols();
        List<String> lines = new ArrayList<>(rows * 2 + 1);

        // Top outer wall
        StringBuilder top = new StringBuilder();
        top.append(palette.boldWhite("╔"));
        for (int c = 0; c < cols; c++) {
            top.append(palette.boldWhite("══"));
            top.append(palette.boldWhite(c == cols - 1 ? "╗" : "═"));
        }
        lines.add(top.toString());

        for (int r = 0; r < rows; r++) {
            // Cell row
            StringBuilder cellLine = new StringBuilder();
            cellLine.append(palette.boldWhite("║"));
            for (int c = 0; c < cols; c++) {
                Position pos = new Position(r, c);
                cellLine.append(renderCellToken(board, pos));
                if (c == cols - 1) {
                    cellLine.append(palette.boldWhite("║"));
                } else {
                    cellLine.append(renderVerticalEdge(board, pos));
                }
            }
            lines.add(cellLine.toString());

            // Horizontal separator below row r
            StringBuilder sep = new StringBuilder();
            if (r == rows - 1) {
                sep.append(palette.boldWhite("╚"));
                for (int c = 0; c < cols; c++) {
                    sep.append(palette.boldWhite("══"));
                    sep.append(palette.boldWhite(c == cols - 1 ? "╝" : "═"));
                }
            } else {
                sep.append(palette.boldWhite("║"));
                for (int c = 0; c < cols; c++) {
                    Position pos = new Position(r, c);
                    sep.append(renderHorizontalEdge(board, pos));
                    if (c == cols - 1) {
                        sep.append(palette.boldWhite("║"));
                    } else {
                        sep.append(renderJunction(board, r, c));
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
        StringBuilder sb = new StringBuilder();
        Hero hero = board.getHero();

        sb.append(palette.boldYellow("=".repeat(79))).append('\n');
        sb.append(
                        palette.boldWhite(
                                String.format(
                                        " %-42s  Turn %-4d  Monsters Left: %-2d",
                                        board.getQuestTitle(),
                                        turnNumber,
                                        board.getAliveMonsters().size())))
                .append('\n');
        sb.append(palette.dim(" Goal: " + board.describeObjectiveProgress())).append('\n');

        for (String line : renderBoardLines(board)) {
            sb.append(line).append('\n');
        }

        sb.append(renderHeroHud(hero, movementDone, actionDone));
        sb.append(renderVisibleThreats(board));
        sb.append(renderLogSection(recentLogs));
        return sb.toString();
    }

    public String renderHeroHud(Hero hero, boolean movementDone, boolean actionDone) {
        String hpBar = buildHpBar(hero.getCurrentHp(), hero.getMaxHp(), 8);
        String weaponStr = formatWeapons(hero);
        String armorStr =
                hero.getEquippedArmor()
                        .map(a -> a.getName() + " " + a.formatStats())
                        .orElse("None");
        String moveTag = movementDone ? palette.dim("Move:DONE") : palette.boldGreen("Move:READY");
        String actTag = actionDone ? palette.dim("Action:DONE") : palette.boldGreen("Action:READY");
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
        sb.append(String.format(" Turn: %s | %s | %s", moveTag, actTag, skillTag));
        if (hero.getBonusAttackDiceBuff() > 0) {
            sb.append(" | ").append(palette.boldYellow("+" + hero.getBonusAttackDiceBuff() + " ATK BUFF"));
        }
        if (hero.getBonusDefenseDiceBuff() > 0) {
            sb.append(" | ").append(palette.boldCyan("+" + hero.getBonusDefenseDiceBuff() + " DEF BUFF"));
        }
        sb.append('\n');
        return sb.toString();
    }

    public String renderVisibleThreats(DungeonBoard board) {
        List<Monster> visible = board.getVisibleAliveMonsters();
        if (visible.isEmpty()) {
            return "";
        }
        Hero hero = board.getHero();
        StringBuilder sb = new StringBuilder();
        sb.append(palette.boldRed(" Visible Enemies: "));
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
            sb.append(palette.dim(" Adventure Log: Ready to explore the dungeon.")).append('\n');
        } else {
            int start = Math.max(0, recentLogs.size() - 6);
            for (int i = start; i < recentLogs.size(); i++) {
                sb.append(" > ").append(recentLogs.get(i)).append('\n');
            }
        }
        sb.append(palette.cyan("-".repeat(79))).append('\n');
        return sb.toString();
    }

    public String renderHelpAndLegend() {
        return String.join(
                "\n",
                palette.boldYellow("=== HEROQUEST LEGEND & TACTICAL GUIDE ==="),
                " Tokens:  @H Hero | GG Goblin | SK Skeleton | EM Skeleton Mage | OR Orc | DS Dread Boss",
                " Props:   $$ Chest | cc Opened | XX Revealed Trap | ++ Shrine | >> Exit Stairs",
                " Terrain: ══/║ Solid Wall | ++/+ Closed Door (step to open) | .. Visible | :: Fog",
                " Turn Rules: Each turn grants 1 Movement (2d6 + class bonus) AND 1 Action (before or after).",
                " Free Actions: [I] Inventory/Equip/Potion, [F] Open Chest/Shrine/Stairs, [H] Help.",
                " Combat Dice: 50% [SKULL] hit | 33.3% [H-SHIELD] hero block | 16.7% [M-SHIELD] monster block.",
                " Tip: Use [S] Search in rooms to reveal hidden traps [XX] and neutralize chest needle traps!",
                palette.boldYellow("========================================="));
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

    private String renderCellToken(DungeonBoard board, Position pos) {
        Visibility vis = board.getVisibility(pos);
        if (vis == Visibility.UNEXPLORED) {
            return palette.darkGray("::");
        }
        if (vis == Visibility.VISIBLE) {
            Optional<Character> ch = board.getCharacterAt(pos);
            if (ch.isPresent()) {
                return colorCharacter(ch.get());
            }
        }
        Optional<PropEntity> prop = board.getPropAt(pos);
        if (prop.isPresent() && prop.get().isVisibleToHero()) {
            return colorProp(prop.get(), vis == Visibility.VISIBLE);
        }
        return vis == Visibility.VISIBLE ? palette.dim("..") : "  ";
    }

    private String colorCharacter(Character ch) {
        String tok = ch.getMapToken();
        if (ch instanceof Hero) {
            return palette.boldCyan(tok);
        }
        if (ch instanceof DreadSorcerer) {
            return palette.boldRed(tok);
        }
        if (ch instanceof Goblin) {
            return palette.boldGreen(tok);
        }
        if (ch instanceof SkeletonMage) {
            return palette.boldMagenta(tok);
        }
        if (ch instanceof OrcWarrior) {
            return palette.red(tok);
        }
        return palette.boldWhite(tok);
    }

    private String colorProp(PropEntity prop, boolean bright) {
        String tok = prop.getMapToken();
        if (!bright) {
            return palette.dim(tok);
        }
        if (prop instanceof TreasureChest chest) {
            return chest.isOpened() ? palette.dim(tok) : palette.boldYellow(tok);
        }
        if (prop instanceof Trap trap) {
            return trap.isActive() ? palette.boldRed(tok) : palette.dim(tok);
        }
        if (prop instanceof AncientShrine shrine) {
            return shrine.isUsed() ? palette.dim(tok) : palette.boldGreen(tok);
        }
        if (prop instanceof StairsExit) {
            return palette.boldCyan(tok);
        }
        return tok;
    }

    private String renderVerticalEdge(DungeonBoard board, Position left) {
        Position right = left.translate(Direction.EAST);
        Visibility vL = board.getVisibility(left);
        Visibility vR = board.getVisibility(right);
        if (vL == Visibility.UNEXPLORED && vR == Visibility.UNEXPLORED) {
            return palette.darkGray(" ");
        }
        boolean bright = vL == Visibility.VISIBLE || vR == Visibility.VISIBLE;
        EdgeType edge = board.getEdge(left, Direction.EAST);
        return switch (edge) {
            case WALL -> bright ? palette.boldWhite("║") : palette.dim("║");
            case CLOSED_DOOR -> bright ? palette.boldYellow("+") : palette.yellow("+");
            case OPEN_DOOR -> bright ? palette.cyan(":") : palette.dim(":");
            case OPEN -> " ";
        };
    }

    private String renderHorizontalEdge(DungeonBoard board, Position top) {
        Position bottom = top.translate(Direction.SOUTH);
        Visibility vT = board.getVisibility(top);
        Visibility vB = board.getVisibility(bottom);
        if (vT == Visibility.UNEXPLORED && vB == Visibility.UNEXPLORED) {
            return "  ";
        }
        boolean bright = vT == Visibility.VISIBLE || vB == Visibility.VISIBLE;
        EdgeType edge = board.getEdge(top, Direction.SOUTH);
        return switch (edge) {
            case WALL -> bright ? palette.boldWhite("══") : palette.dim("══");
            case CLOSED_DOOR -> bright ? palette.boldYellow("++") : palette.yellow("++");
            case OPEN_DOOR -> bright ? palette.cyan("··") : palette.dim("··");
            case OPEN -> "  ";
        };
    }

    private String renderJunction(DungeonBoard board, int r, int c) {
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
            return " ";
        }
        boolean anyVisible =
                board.getVisibility(tl) == Visibility.VISIBLE
                        || board.getVisibility(tr) == Visibility.VISIBLE
                        || board.getVisibility(bl) == Visibility.VISIBLE
                        || board.getVisibility(br) == Visibility.VISIBLE;

        boolean hasEdge =
                board.getEdge(tl, Direction.EAST) != EdgeType.OPEN
                        || board.getEdge(tl, Direction.SOUTH) != EdgeType.OPEN
                        || board.getEdge(tr, Direction.SOUTH) != EdgeType.OPEN
                        || board.getEdge(bl, Direction.EAST) != EdgeType.OPEN;
        if (!hasEdge) {
            return " ";
        }
        return anyVisible ? palette.boldWhite("┼") : palette.dim("┼");
    }

    private String buildHpBar(int current, int max, int width) {
        int filled = (int) Math.round((double) current / Math.max(1, max) * width);
        String bar = "[" + "#".repeat(Math.max(0, filled)) + "-".repeat(Math.max(0, width - filled)) + "]";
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
