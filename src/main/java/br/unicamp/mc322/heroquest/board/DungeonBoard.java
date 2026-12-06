package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.dice.DiceRoller;
import br.unicamp.mc322.heroquest.entity.Character;
import br.unicamp.mc322.heroquest.entity.hero.Hero;
import br.unicamp.mc322.heroquest.entity.monster.Monster;
import br.unicamp.mc322.heroquest.entity.prop.AncientShrine;
import br.unicamp.mc322.heroquest.entity.prop.PropEntity;
import br.unicamp.mc322.heroquest.entity.prop.StairsExit;
import br.unicamp.mc322.heroquest.entity.prop.Trap;
import br.unicamp.mc322.heroquest.entity.prop.TreasureChest;
import br.unicamp.mc322.heroquest.exception.IllegalMoveException;
import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;
import br.unicamp.mc322.heroquest.model.Visibility;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

/**
 * Deep dungeon board module encapsulating:
 * <ul>
 *   <li>Symmetric wall and door edges ({@link EdgeType}) with zero corner overwrite bugs</li>
 *   <li>Separated character occupancy vs. persistent floor props ({@link PropEntity})</li>
 *   <li>Exact Amanatides-Woo grid DDA line-of-sight and 3-state fog-of-war ({@link Visibility})</li>
 *   <li>BFS shortest-path routing and room-based monster alertness</li>
 * </ul>
 */
public final class DungeonBoard {

    public static final int CLASSIC_ROWS = 19;
    public static final int CLASSIC_COLS = 26;

    private final int rows;
    private final int cols;
    private final int[][] roomIds;
    private final Visibility[][] visibility;
    private final Character[][] characters;
    private final PropEntity[][] props;
    private final List<List<EnumMap<Direction, EdgeType>>> edges;

    private Hero hero;
    private final List<Monster> monsters = new ArrayList<>();
    private final String questTitle;
    private final String questBriefing;
    private final QuestObjective objective;

    public DungeonBoard(
            int rows, int cols, String questTitle, String questBriefing, QuestObjective objective) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Board dimensions must be positive");
        }
        this.rows = rows;
        this.cols = cols;
        this.questTitle = Objects.requireNonNull(questTitle, "questTitle must not be null");
        this.questBriefing = Objects.requireNonNull(questBriefing, "questBriefing must not be null");
        this.objective = Objects.requireNonNull(objective, "objective must not be null");

        this.roomIds = new int[rows][cols];
        this.visibility = new Visibility[rows][cols];
        this.characters = new Character[rows][cols];
        this.props = new PropEntity[rows][cols];
        this.edges = new ArrayList<>(rows);

        for (int r = 0; r < rows; r++) {
            List<EnumMap<Direction, EdgeType>> rowEdges = new ArrayList<>(cols);
            for (int c = 0; c < cols; c++) {
                this.visibility[r][c] = Visibility.UNEXPLORED;
                EnumMap<Direction, EdgeType> cellEdges = new EnumMap<>(Direction.class);
                for (Direction d : Direction.values()) {
                    cellEdges.put(d, EdgeType.OPEN);
                }
                if (r == 0) {
                    cellEdges.put(Direction.NORTH, EdgeType.WALL);
                }
                if (r == rows - 1) {
                    cellEdges.put(Direction.SOUTH, EdgeType.WALL);
                }
                if (c == 0) {
                    cellEdges.put(Direction.WEST, EdgeType.WALL);
                }
                if (c == cols - 1) {
                    cellEdges.put(Direction.EAST, EdgeType.WALL);
                }
                rowEdges.add(cellEdges);
            }
            this.edges.add(rowEdges);
        }
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public String getQuestTitle() {
        return questTitle;
    }

    public String getQuestBriefing() {
        return questBriefing;
    }

    public QuestObjective getObjective() {
        return objective;
    }

    public boolean isInBounds(Position pos) {
        return pos != null
                && pos.row() >= 0
                && pos.row() < rows
                && pos.col() >= 0
                && pos.col() < cols;
    }

    public EdgeType getEdge(Position pos, Direction dir) {
        validateBounds(pos);
        return edges.get(pos.row()).get(pos.col()).get(dir);
    }

    /**
     * Sets an edge barrier symmetrically on both sides of the shared border.
     */
    public void setEdge(Position pos, Direction dir, EdgeType type) {
        validateBounds(pos);
        Objects.requireNonNull(dir, "dir must not be null");
        Objects.requireNonNull(type, "type must not be null");
        edges.get(pos.row()).get(pos.col()).put(dir, type);
        Position neighbor = pos.translate(dir);
        if (isInBounds(neighbor)) {
            edges.get(neighbor.row()).get(neighbor.col()).put(dir.opposite(), type);
        }
    }

    public void defineRoom(int roomId, int rowStart, int rowEnd, int colStart, int colEnd) {
        for (int r = rowStart; r <= rowEnd; r++) {
            for (int c = colStart; c <= colEnd; c++) {
                Position p = new Position(r, c);
                if (isInBounds(p)) {
                    roomIds[r][c] = roomId;
                }
            }
        }
    }

    public int getRoomId(Position pos) {
        validateBounds(pos);
        return roomIds[pos.row()][pos.col()];
    }

    public Visibility getVisibility(Position pos) {
        validateBounds(pos);
        return visibility[pos.row()][pos.col()];
    }

    public void placeHero(Hero hero, Position startPos) {
        Objects.requireNonNull(hero, "hero must not be null");
        validateBounds(startPos);
        if (this.hero != null) {
            Position old = this.hero.getPosition();
            if (isInBounds(old) && characters[old.row()][old.col()] == this.hero) {
                characters[old.row()][old.col()] = null;
            }
        }
        this.hero = hero;
        hero.setPosition(startPos);
        characters[startPos.row()][startPos.col()] = hero;
        updateVisibility();
    }

    public Hero getHero() {
        return hero;
    }

    public void spawnMonster(Monster monster) {
        Objects.requireNonNull(monster, "monster must not be null");
        Position pos = monster.getPosition();
        validateBounds(pos);
        if (characters[pos.row()][pos.col()] != null) {
            throw new IllegalStateException("Tile " + pos.formatCoord() + " already occupied.");
        }
        monsters.add(monster);
        characters[pos.row()][pos.col()] = monster;
        if (visibility[pos.row()][pos.col()] == Visibility.VISIBLE) {
            monster.setAlerted(true);
        }
    }

    public void placeProp(PropEntity prop) {
        Objects.requireNonNull(prop, "prop must not be null");
        Position pos = prop.getPosition();
        validateBounds(pos);
        props[pos.row()][pos.col()] = prop;
    }

    public Optional<PropEntity> getPropAt(Position pos) {
        if (!isInBounds(pos)) {
            return Optional.empty();
        }
        return Optional.ofNullable(props[pos.row()][pos.col()]);
    }

    public Optional<Character> getCharacterAt(Position pos) {
        if (!isInBounds(pos)) {
            return Optional.empty();
        }
        Character c = characters[pos.row()][pos.col()];
        return (c != null && c.isAlive()) ? Optional.of(c) : Optional.empty();
    }

    public boolean isTileOccupiedByCharacter(Position pos) {
        return getCharacterAt(pos).isPresent();
    }

    public List<Monster> getAllMonsters() {
        return Collections.unmodifiableList(monsters);
    }

    public List<Monster> getAliveMonsters() {
        return monsters.stream().filter(Monster::isAlive).toList();
    }

    public List<Monster> getVisibleAliveMonsters() {
        return monsters.stream()
                .filter(Monster::isAlive)
                .filter(m -> visibility[m.getPosition().row()][m.getPosition().col()] == Visibility.VISIBLE)
                .toList();
    }

    public List<Character> getOrthogonalCharacters(Position center) {
        List<Character> result = new ArrayList<>(4);
        for (Direction dir : Direction.values()) {
            Position neighbor = center.translate(dir);
            if (isInBounds(neighbor) && !getEdge(center, dir).blocksMovement(false)) {
                getCharacterAt(neighbor).ifPresent(result::add);
            }
        }
        return result;
    }

    public List<Position> getLegalStepPositions(Position from, boolean canOpenDoors) {
        List<Position> nexts = new ArrayList<>(4);
        for (Direction dir : Direction.values()) {
            EdgeType edge = getEdge(from, dir);
            if (!edge.blocksMovement(canOpenDoors)) {
                Position candidate = from.translate(dir);
                if (isInBounds(candidate)) {
                    nexts.add(candidate);
                }
            }
        }
        return nexts;
    }

    public Optional<Position> findAdjacentFreeTile(Position center) {
        for (Direction dir : Direction.values()) {
            if (!getEdge(center, dir).blocksMovement(false)) {
                Position p = center.translate(dir);
                if (isInBounds(p) && !isTileOccupiedByCharacter(p)) {
                    return Optional.of(p);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Moves the hero one orthogonal step, automatically opening closed doors, updating 3-state fog-of-war,
     * triggering active floor traps, and detecting adjacent traps for Dwarves.
     */
    public StepOutcome moveHeroStep(Direction dir, DiceRoller dice) throws IllegalMoveException {
        Objects.requireNonNull(dir, "direction must not be null");
        if (hero == null || !hero.isAlive()) {
            throw new IllegalMoveException("Hero cannot move.");
        }
        Position from = hero.getPosition();
        EdgeType edge = getEdge(from, dir);
        if (edge == EdgeType.WALL) {
            throw new IllegalMoveException("A solid wall blocks your path to the " + dir + ".");
        }
        Position dest = from.translate(dir);
        if (!isInBounds(dest)) {
            throw new IllegalMoveException("Cannot move outside the dungeon boundaries.");
        }

        List<String> events = new ArrayList<>();
        boolean openedDoor = false;
        if (edge == EdgeType.CLOSED_DOOR) {
            setEdge(from, dir, EdgeType.OPEN_DOOR);
            openedDoor = true;
            events.add("You push open a heavy dungeon door!");
            events.addAll(updateVisibility());
        }

        Optional<Character> occupant = getCharacterAt(dest);
        if (occupant.isPresent()) {
            if (openedDoor) {
                // Door was opened, revealing an enemy standing right behind it!
                return new StepOutcome(from, true, true, events);
            }
            throw new IllegalMoveException(
                    "Tile is occupied by " + occupant.get().getName() + ". Attack it instead!");
        }

        characters[from.row()][from.col()] = null;
        hero.setPosition(dest);
        characters[dest.row()][dest.col()] = hero;

        events.addAll(updateVisibility());

        boolean halted = false;
        PropEntity floorProp = props[dest.row()][dest.col()];
        if (floorProp instanceof Trap trap && trap.isActive()) {
            events.add(trap.trigger(hero));
            if (trap.getType().endsMovement() || !hero.isAlive()) {
                halted = true;
            }
        } else if (floorProp instanceof TreasureChest chest && !chest.isOpened()) {
            events.add("You stand beside an unopened Treasure Chest [$$]. Press [F] to open it!");
        } else if (floorProp instanceof AncientShrine shrine && !shrine.isUsed()) {
            events.add("You stand before an Ancient Shrine [++]. Press [F] to receive its blessing!");
        } else if (floorProp instanceof StairsExit) {
            if (isExitUnlocked()) {
                events.add("You reached the unlocked Exit Stairs [>>]! Press [F] to complete the quest!");
            } else {
                events.add("Exit Stairs [>>] are sealed until the quest objective is complete.");
            }
        }

        if (hero.isAlive() && hero.autoDetectsAdjacentTraps()) {
            for (Direction d : Direction.values()) {
                if (!getEdge(dest, d).blocksVision()) {
                    Position adj = dest.translate(d);
                    if (isInBounds(adj) && props[adj.row()][adj.col()] instanceof Trap adjTrap) {
                        if (adjTrap.reveal()) {
                            events.add(
                                    "Dwarf Trap Sense: spotted a hidden "
                                            + adjTrap.getName()
                                            + " at "
                                            + adj.formatCoord()
                                            + "!");
                        }
                    }
                }
            }
        }

        return new StepOutcome(dest, openedDoor, halted, events);
    }

    /**
     * Moves a monster one legal step onto an unoccupied tile.
     */
    public boolean moveMonsterOneStep(Monster monster, Position nextPos) {
        if (!monster.isAlive() || !isInBounds(nextPos)) {
            return false;
        }
        Position from = monster.getPosition();
        if (from.manhattanDistanceTo(nextPos) != 1) {
            return false;
        }
        Direction dir = directionBetween(from, nextPos);
        if (dir == null || getEdge(from, dir).blocksMovement(false)) {
            return false;
        }
        if (isTileOccupiedByCharacter(nextPos)) {
            return false;
        }
        characters[from.row()][from.col()] = null;
        monster.setPosition(nextPos);
        characters[nextPos.row()][nextPos.col()] = monster;
        if (visibility[nextPos.row()][nextPos.col()] == Visibility.VISIBLE) {
            monster.setAlerted(true);
        }
        return true;
    }

    /**
     * Teleports a character cleanly to a validated unoccupied destination tile.
     */
    public void teleportCharacter(Character character, Position destination)
            throws IllegalMoveException {
        if (!isInBounds(destination)) {
            throw new IllegalMoveException("Destination out of bounds.");
        }
        if (isTileOccupiedByCharacter(destination)) {
            throw new IllegalMoveException("Destination tile is occupied.");
        }
        Position old = character.getPosition();
        if (isInBounds(old) && characters[old.row()][old.col()] == character) {
            characters[old.row()][old.col()] = null;
        }
        character.setPosition(destination);
        characters[destination.row()][destination.col()] = character;
        if (character == hero) {
            updateVisibility();
        }
    }

    /**
     * Removes a defeated character from occupancy and grants hero bounty/kill credit if a monster fell.
     */
    public String handleCharacterDefeat(Character defeated, Character killer) {
        Position pos = defeated.getPosition();
        if (isInBounds(pos) && characters[pos.row()][pos.col()] == defeated) {
            characters[pos.row()][pos.col()] = null;
        }
        if (defeated instanceof Monster monster) {
            if (hero != null) {
                hero.recordMonsterSlain();
                hero.addGold(monster.getGoldReward());
            }
            return monster.getName() + " was SLAIN! (+" + monster.getGoldReward() + "g bounty)";
        }
        return defeated.getName() + " has fallen in the dungeon!";
    }

    /**
     * Searches the hero's current room (and tiles within Manhattan distance 3 in LOS)
     * to reveal hidden traps and disarm chest needle traps.
     */
    public List<String> searchNearby(Hero searcher) {
        Position origin = searcher.getPosition();
        int heroRoom = getRoomId(origin);
        List<String> discoveries = new ArrayList<>();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Position p = new Position(r, c);
                boolean inSameRoom = heroRoom > 0 && roomIds[r][c] == heroRoom;
                boolean inRadius = origin.manhattanDistanceTo(p) <= 3 && hasLineOfSight(origin, p);
                if (!inSameRoom && !inRadius) {
                    continue;
                }
                PropEntity prop = props[r][c];
                if (prop instanceof Trap trap && trap.reveal()) {
                    discoveries.add(
                            "Revealed hidden " + trap.getName() + " [XX] at " + p.formatCoord() + "!");
                } else if (prop instanceof TreasureChest chest && !chest.isOpened()) {
                    chest.markInspectedSafe();
                    discoveries.add(
                            "Inspected Treasure Chest [$$] at "
                                    + p.formatCoord()
                                    + " — trap mechanism neutralized.");
                }
            }
        }
        if (discoveries.isEmpty()) {
            discoveries.add("You searched carefully, but found no hidden traps or secrets nearby.");
        }
        return discoveries;
    }

    /**
     * Exact Amanatides-Woo grid DDA line-of-sight check between two cells.
     * Respects walls, closed doors, and same-room interior visibility.
     */
    public boolean hasLineOfSight(Position from, Position to) {
        if (!isInBounds(from) || !isInBounds(to)) {
            return false;
        }
        if (from.equals(to)) {
            return true;
        }
        int r0 = from.row();
        int c0 = from.col();
        int r1 = to.row();
        int c1 = to.col();

        if (roomIds[r0][c0] > 0 && roomIds[r0][c0] == roomIds[r1][c1]) {
            return true;
        }

        int dr = r1 - r0;
        int dc = c1 - c0;
        int stepR = Integer.compare(dr, 0);
        int stepC = Integer.compare(dc, 0);

        double tDeltaR = (dr == 0) ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dr);
        double tDeltaC = (dc == 0) ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dc);
        double tMaxR = (dr == 0) ? Double.POSITIVE_INFINITY : tDeltaR * 0.5;
        double tMaxC = (dc == 0) ? Double.POSITIVE_INFINITY : tDeltaC * 0.5;

        int curR = r0;
        int curC = c0;
        final double eps = 1e-9;

        while (curR != r1 || curC != c1) {
            if (Math.abs(tMaxR - tMaxC) < eps) {
                // Exact corner crossing: require at least one unblocked L-bend around the corner
                Direction dR = stepR > 0 ? Direction.SOUTH : Direction.NORTH;
                Direction dC = stepC > 0 ? Direction.EAST : Direction.WEST;
                Position cur = new Position(curR, curC);
                Position viaR = cur.translate(dR);
                Position viaC = cur.translate(dC);
                boolean pathR =
                        !getEdge(cur, dR).blocksVision()
                                && isInBounds(viaR)
                                && !getEdge(viaR, dC).blocksVision();
                boolean pathC =
                        !getEdge(cur, dC).blocksVision()
                                && isInBounds(viaC)
                                && !getEdge(viaC, dR).blocksVision();
                if (!pathR && !pathC) {
                    return false;
                }
                curR += stepR;
                curC += stepC;
                tMaxR += tDeltaR;
                tMaxC += tDeltaC;
            } else if (tMaxR < tMaxC) {
                Direction dR = stepR > 0 ? Direction.SOUTH : Direction.NORTH;
                if (getEdge(new Position(curR, curC), dR).blocksVision()) {
                    return false;
                }
                curR += stepR;
                tMaxR += tDeltaR;
            } else {
                Direction dC = stepC > 0 ? Direction.EAST : Direction.WEST;
                if (getEdge(new Position(curR, curC), dC).blocksVision()) {
                    return false;
                }
                curC += stepC;
                tMaxC += tDeltaC;
            }
        }
        return true;
    }

    /**
     * Recomputes 3-state fog-of-war visibility from the Hero's current position and wakes newly seen monsters.
     */
    public List<String> updateVisibility() {
        if (hero == null) {
            return List.of();
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (visibility[r][c] == Visibility.VISIBLE) {
                    visibility[r][c] = Visibility.EXPLORED_FOG;
                }
            }
        }

        Position heroPos = hero.getPosition();
        Set<Integer> roomsToReveal = new HashSet<>();
        int heroRoom = getRoomId(heroPos);
        if (heroRoom > 0) {
            roomsToReveal.add(heroRoom);
        }

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Position p = new Position(r, c);
                if (hasLineOfSight(heroPos, p)) {
                    visibility[r][c] = Visibility.VISIBLE;
                    if (roomIds[r][c] > 0 && heroPos.manhattanDistanceTo(p) <= 6) {
                        // Looking through an open door illuminates the room interior
                        roomsToReveal.add(roomIds[r][c]);
                    }
                }
            }
        }

        for (int roomId : roomsToReveal) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (roomIds[r][c] == roomId) {
                        visibility[r][c] = Visibility.VISIBLE;
                    }
                }
            }
        }

        List<String> alerts = new ArrayList<>();
        for (Monster monster : monsters) {
            if (monster.isAlive()
                    && !monster.isAlerted()
                    && visibility[monster.getPosition().row()][monster.getPosition().col()]
                            == Visibility.VISIBLE) {
                monster.setAlerted(true);
                alerts.add(
                        "ALERT! You spot a "
                                + monster.getName()
                                + " ["
                                + monster.getMapToken()
                                + "] at "
                                + monster.getPosition().formatCoord()
                                + "!");
            }
        }
        return alerts;
    }

    /**
     * Shortest-path BFS returning the immediate next tile from {@code start} toward {@code target}.
     */
    public Optional<Position> findNextStepBfs(
            Position start, Position target, boolean allowClosedDoors) {
        if (!isInBounds(start) || !isInBounds(target) || start.equals(target)) {
            return Optional.empty();
        }
        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Position> parent = new HashMap<>();
        queue.add(start);
        parent.put(start, start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(target)) {
                Position step = target;
                while (!parent.get(step).equals(start)) {
                    step = parent.get(step);
                }
                return Optional.of(step);
            }
            for (Direction dir : Direction.values()) {
                if (getEdge(current, dir).blocksMovement(allowClosedDoors)) {
                    continue;
                }
                Position next = current.translate(dir);
                if (!isInBounds(next) || parent.containsKey(next)) {
                    continue;
                }
                if (!next.equals(target) && isTileOccupiedByCharacter(next)) {
                    continue;
                }
                parent.put(next, current);
                queue.add(next);
            }
        }
        return Optional.empty();
    }

    /**
     * Computes all tiles reachable from {@code start} (treating closed doors as passable if {@code allowClosedDoors}).
     */
    public Set<Position> computeReachablePositions(Position start, boolean allowClosedDoors) {
        validateBounds(start);
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            for (Direction dir : Direction.values()) {
                if (getEdge(cur, dir).blocksMovement(allowClosedDoors)) {
                    continue;
                }
                Position next = cur.translate(dir);
                if (isInBounds(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    public boolean isExitUnlocked() {
        return switch (objective) {
            case CLEAR_ALL_MONSTERS, CLEAR_AND_ESCAPE -> getAliveMonsters().isEmpty();
            case SLAY_BOSS_AND_ESCAPE -> monsters.stream().noneMatch(m -> m.isBoss() && m.isAlive());
        };
    }

    public Optional<Position> findExitStairsPosition() {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (props[r][c] instanceof StairsExit) {
                    return Optional.of(new Position(r, c));
                }
            }
        }
        return Optional.empty();
    }

    public String describeObjectiveProgress() {
        return switch (objective) {
            case CLEAR_ALL_MONSTERS ->
                    "Defeat all monsters (" + getAliveMonsters().size() + " remaining)";
            case CLEAR_AND_ESCAPE -> {
                int remaining = getAliveMonsters().size();
                yield remaining > 0
                        ? "Slay dungeon monsters (" + remaining + " left), then reach Stairs [>>]"
                        : "Stairs [>>] UNLOCKED! Step on [>>] and press [F] to finish!";
            }
            case SLAY_BOSS_AND_ESCAPE -> {
                boolean bossAlive = monsters.stream().anyMatch(m -> m.isBoss() && m.isAlive());
                yield bossAlive
                        ? "Slay the Dread Sorcerer [DS] in Zargon's Sanctum, then escape via [>>]"
                        : "Dread Sorcerer SLAIN! Reach Stairs [>>] and press [F] to claim victory!";
            }
        };
    }

    private Direction directionBetween(Position from, Position to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        for (Direction d : Direction.values()) {
            if (d.deltaRow() == dr && d.deltaCol() == dc) {
                return d;
            }
        }
        return null;
    }

    private void validateBounds(Position pos) {
        if (!isInBounds(pos)) {
            throw new IllegalArgumentException("Position out of bounds: " + pos);
        }
    }
}
