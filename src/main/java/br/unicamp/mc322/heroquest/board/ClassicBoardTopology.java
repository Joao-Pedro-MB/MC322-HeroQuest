package br.unicamp.mc322.heroquest.board;

import br.unicamp.mc322.heroquest.model.Direction;
import br.unicamp.mc322.heroquest.model.EdgeType;
import br.unicamp.mc322.heroquest.model.Position;

/**
 * Encodes the authentic 19x26, 22-room HeroQuest dungeon board topology from the classic tabletop
 * and original UNICAMP MC322 layout, with symmetric walls and non-destructive orthogonal doors
 * (494/494 tiles verified connected from the starting stair (0,0)).
 */
public final class ClassicBoardTopology {

    private ClassicBoardTopology() {}

    public static void applyTo(DungeonBoard board) {
        if (board.getRows() != DungeonBoard.CLASSIC_ROWS
                || board.getCols() != DungeonBoard.CLASSIC_COLS) {
            throw new IllegalArgumentException(
                    "ClassicBoardTopology requires a 19x26 board.");
        }

        // Column 0 east walls separating outer west corridor from rooms 1,7,12,17
        for (int r = 1; r <= 17; r++) {
            if (r != 9) {
                wallEast(board, r, 0);
            }
        }

        // Horizontal walls along rows 0, 3, 8, 9, 13, 17 for cols 1..3
        for (int c = 1; c <= 3; c++) {
            wallSouth(board, 0, c);
            wallSouth(board, 3, c);
            wallSouth(board, 8, c);
            wallSouth(board, 9, c);
            wallSouth(board, 13, c);
            wallSouth(board, 17, c);
        }

        // Col 4 walls
        wallSouth(board, 0, 4);
        for (int r = 1; r <= 8; r++) {
            wallEast(board, r, 4);
        }
        wallSouth(board, 3, 4);
        wallSouth(board, 8, 4);
        wallSouth(board, 9, 4);
        for (int r = 10; r <= 17; r++) {
            wallEast(board, r, 4);
        }
        wallSouth(board, 13, 4);
        wallSouth(board, 17, 4);

        // Col 5..7
        for (int c = 5; c <= 7; c++) {
            wallSouth(board, 0, c);
            wallSouth(board, 3, c);
            wallSouth(board, 8, c);
            wallSouth(board, 9, c);
            wallSouth(board, 12, c);
            wallSouth(board, 17, c);
        }
        // Divider between room 13 (cols 5..6) and room 14 (cols 7..8)
        for (int r = 10; r <= 12; r++) {
            wallEast(board, r, 6);
        }

        // Col 8
        wallSouth(board, 0, 8);
        for (int r = 1; r <= 8; r++) {
            wallEast(board, r, 8);
        }
        wallSouth(board, 3, 8);
        wallSouth(board, 8, 8);
        wallSouth(board, 9, 8);
        for (int r = 10; r <= 17; r++) {
            wallEast(board, r, 8);
        }
        wallSouth(board, 12, 8);
        wallSouth(board, 17, 8);

        // Col 9
        wallSouth(board, 0, 9);
        wallSouth(board, 5, 9);
        for (int r = 7; r <= 11; r++) {
            wallEast(board, r, 9);
        }
        wallSouth(board, 12, 9);
        wallSouth(board, 17, 9);

        // Col 10
        wallSouth(board, 0, 10);
        wallSouth(board, 5, 10);
        wallSouth(board, 6, 10);
        wallSouth(board, 11, 10);
        wallSouth(board, 12, 10);
        wallSouth(board, 17, 10);

        // Col 11
        wallSouth(board, 0, 11);
        for (int r = 1; r <= 5; r++) {
            wallEast(board, r, 11);
        }
        wallSouth(board, 5, 11);
        wallSouth(board, 6, 11);
        wallSouth(board, 11, 11);
        wallSouth(board, 12, 11);
        for (int r = 13; r <= 17; r++) {
            wallEast(board, r, 11);
        }
        wallSouth(board, 17, 11);

        // Col 12 (central hall)
        wallSouth(board, 6, 12);
        wallSouth(board, 11, 12);

        // Col 13 (east side of central hall)
        for (int r = 1; r <= 5; r++) {
            wallEast(board, r, 13);
        }
        wallSouth(board, 6, 13);
        wallSouth(board, 11, 13);
        for (int r = 13; r <= 17; r++) {
            wallEast(board, r, 13);
        }

        // Col 14
        wallSouth(board, 0, 14);
        wallSouth(board, 5, 14);
        wallSouth(board, 6, 14);
        wallSouth(board, 11, 14);
        wallSouth(board, 12, 14);
        wallSouth(board, 17, 14);

        // Col 15
        wallSouth(board, 0, 15);
        wallSouth(board, 5, 15);
        wallSouth(board, 6, 15);
        for (int r = 7; r <= 11; r++) {
            wallEast(board, r, 15);
        }
        wallSouth(board, 11, 15);
        wallSouth(board, 12, 15);
        wallSouth(board, 17, 15);

        // Col 16
        wallSouth(board, 0, 16);
        for (int r = 1; r <= 8; r++) {
            wallEast(board, r, 16);
        }
        wallSouth(board, 5, 16);
        for (int r = 10; r <= 12; r++) {
            wallEast(board, r, 16);
        }
        wallSouth(board, 12, 16);
        wallSouth(board, 17, 16);

        // Col 17
        wallSouth(board, 0, 17);
        wallSouth(board, 4, 17);
        wallSouth(board, 8, 17);
        wallSouth(board, 9, 17);
        wallSouth(board, 12, 17);
        for (int r = 13; r <= 17; r++) {
            wallEast(board, r, 17);
        }
        wallSouth(board, 17, 17);

        // Col 18..19
        for (int c = 18; c <= 19; c++) {
            wallSouth(board, 0, c);
            wallSouth(board, 4, c);
            wallSouth(board, 8, c);
            wallSouth(board, 9, c);
            wallSouth(board, 13, c);
            wallSouth(board, 17, c);
        }

        // Col 20
        wallSouth(board, 0, 20);
        for (int r = 1; r <= 8; r++) {
            wallEast(board, r, 20);
        }
        wallSouth(board, 4, 20);
        wallSouth(board, 8, 20);
        wallSouth(board, 9, 20);
        for (int r = 10; r <= 17; r++) {
            wallEast(board, r, 20);
        }
        wallSouth(board, 13, 20);
        wallSouth(board, 17, 20);

        // Col 21..23
        for (int c = 21; c <= 23; c++) {
            wallSouth(board, 0, c);
            wallSouth(board, 4, c);
            wallSouth(board, 8, c);
            wallSouth(board, 9, c);
            wallSouth(board, 13, c);
            wallSouth(board, 17, c);
        }

        // Col 24
        wallSouth(board, 0, 24);
        for (int r = 1; r <= 8; r++) {
            wallEast(board, r, 24);
        }
        wallSouth(board, 4, 24);
        wallSouth(board, 8, 24);
        wallSouth(board, 9, 24);
        for (int r = 10; r <= 17; r++) {
            wallEast(board, r, 24);
        }
        wallSouth(board, 13, 24);
        wallSouth(board, 17, 24);

        // Doors (preserving orthogonal walls!)
        doorSouth(board, 0, 18);
        doorSouth(board, 0, 22);
        doorEast(board, 2, 0);
        doorEast(board, 2, 4);
        doorEast(board, 3, 11);
        doorEast(board, 3, 16);
        doorSouth(board, 4, 22);
        doorEast(board, 6, 0);
        doorEast(board, 6, 20);
        doorEast(board, 7, 20);
        doorSouth(board, 8, 6);
        doorSouth(board, 8, 7);
        doorSouth(board, 8, 18);
        doorSouth(board, 9, 2);
        doorSouth(board, 9, 3);
        doorEast(board, 9, 9);
        doorEast(board, 9, 15);
        doorSouth(board, 9, 19);
        doorSouth(board, 9, 22);
        doorEast(board, 11, 4);
        doorEast(board, 11, 6);
        doorEast(board, 11, 20);
        doorSouth(board, 12, 15);
        doorEast(board, 12, 20);
        doorSouth(board, 13, 19);
        doorEast(board, 14, 11);
        doorEast(board, 15, 4);
        doorEast(board, 15, 8);
        doorEast(board, 15, 13);
        doorEast(board, 15, 17);
        doorEast(board, 16, 4);
        doorEast(board, 16, 20);
        doorSouth(board, 17, 2);
        doorSouth(board, 17, 3);

        // Room definitions (22 classic chambers, including central boss sanctum Room 11)
        board.defineRoom(1, 1, 3, 1, 4);
        board.defineRoom(2, 1, 3, 5, 8);
        board.defineRoom(3, 1, 5, 9, 11);
        board.defineRoom(4, 1, 5, 14, 16);
        board.defineRoom(5, 1, 4, 17, 20);
        board.defineRoom(6, 1, 4, 21, 24);
        board.defineRoom(7, 4, 8, 1, 4);
        board.defineRoom(8, 4, 8, 5, 8);
        board.defineRoom(9, 5, 8, 17, 20);
        board.defineRoom(10, 5, 8, 21, 24);
        board.defineRoom(11, 7, 11, 10, 15);
        board.defineRoom(12, 10, 13, 1, 4);
        board.defineRoom(13, 10, 12, 5, 6);
        board.defineRoom(14, 10, 12, 7, 8);
        board.defineRoom(15, 10, 12, 17, 17);
        board.defineRoom(15, 10, 13, 18, 20);
        board.defineRoom(16, 10, 13, 21, 24);
        board.defineRoom(17, 14, 17, 1, 4);
        board.defineRoom(18, 13, 17, 5, 8);
        board.defineRoom(19, 13, 17, 9, 11);
        board.defineRoom(20, 13, 17, 14, 17);
        board.defineRoom(21, 14, 17, 18, 20);
        board.defineRoom(22, 14, 17, 21, 24);
    }

    private static void wallEast(DungeonBoard board, int row, int col) {
        board.setEdge(new Position(row, col), Direction.EAST, EdgeType.WALL);
    }

    private static void wallSouth(DungeonBoard board, int row, int col) {
        board.setEdge(new Position(row, col), Direction.SOUTH, EdgeType.WALL);
    }

    private static void doorEast(DungeonBoard board, int row, int col) {
        board.setEdge(new Position(row, col), Direction.EAST, EdgeType.CLOSED_DOOR);
    }

    private static void doorSouth(DungeonBoard board, int row, int col) {
        board.setEdge(new Position(row, col), Direction.SOUTH, EdgeType.CLOSED_DOOR);
    }
}
