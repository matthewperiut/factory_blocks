package com.periut.factoryblocks.block;

import net.minecraft.util.math.Direction;

/** Which of the nine tiles (1..9, reading order) a 3x3 pattern shows on a face, as seen by someone facing it. */
public final class GiantTile {
    // ponytail: every giant block here is 3x3; read the model's dimensions if one ever is not.
    private static final int SIZE = 3;

    private GiantTile() {
    }

    public static int index(Direction face, int x, int y, int z) {
        int column = switch (face) {
            case NORTH -> -1 - x;
            case SOUTH, UP, DOWN -> x;
            case WEST -> z;
            case EAST -> -1 - z;
        };
        int row = switch (face) {
            case UP -> z;
            case DOWN -> -1 - z;
            default -> -1 - y;
        };
        return 1 + Math.floorMod(column, SIZE) + Math.floorMod(row, SIZE) * SIZE;
    }
}
