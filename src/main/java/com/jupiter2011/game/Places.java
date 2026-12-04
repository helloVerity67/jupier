package com.jupiter2011.game;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** All fixed coordinates of the "space" dimension. */
public final class Places {
    private Places() {}

    // Ship grid: 8 x 6 cells of 12x12 blocks = 48 rooms. Walls are on multiples of 12.
    public static final int CELL = 12, COLS = 8, ROWS = 6;
    public static final int FLOOR = 64, HEIGHT = 5;
    public static final int CEIL = FLOOR + HEIGHT + 1;

    public static BlockPos at(int c, int r, int lx, int lz) {
        return new BlockPos(c * CELL + lx, FLOOR + 1, r * CELL + lz);
    }

    public static Vec3d vec(int c, int r, int lx, int lz) {
        return new Vec3d(c * CELL + lx + 0.5, FLOOR + 1, r * CELL + lz + 0.5);
    }

    public static boolean isHall(int c, int r) { return c >= 6 && r >= 4; }

    // ---- named rooms {col,row} ----
    public static final int[] AIRLOCK = {3, 0}, BRIDGE = {3, 2}, BATH = {1, 1}, TOOLS = {2, 3},
            GALLEY = {6, 1}, LOUNGE = {4, 3}, BIOLAB = {5, 2}, ALGO_ROOM = {4, 4}, CARGO = {2, 5},
            STORAGE = {7, 2}, GREENHOUSE = {1, 3}, WORKSHOP = {0, 5};

    public static Vec3d center(int[] cell) { return vec(cell[0], cell[1], 6, 6); }

    public static final Vec3d HALL_CENTER = new Vec3d(84.5, FLOOR + 1, 60.5);
    public static final BlockPos TOILET = at(BATH[0], BATH[1], 2, 2);
    public static final BlockPos TOOL_CRATE = at(TOOLS[0], TOOLS[1], 3, 3);
    public static final BlockPos SNACK_CRATE = at(GALLEY[0], GALLEY[1], 3, 3);
    public static final BlockPos DRINK = at(LOUNGE[0], LOUNGE[1], 8, 3);
    public static final BlockPos MARKER = new BlockPos(-3, 60, -3);

    public static BlockPos locker(int i) { return at(CARGO[0], CARGO[1], 2 + i, 10); }

    // ---- moon ----
    public static final int MOON_X = 30000, MOON_Z = 0, MOON_Y = 64;
    public static final BlockPos MOON_MARKER = new BlockPos(MOON_X, 50, MOON_Z);
    public static final Vec3d MOON_SPAWN = new Vec3d(MOON_X + 0.5, MOON_Y + 1, MOON_Z + 8.5);
    public static final BlockPos MOON_ROCKET = new BlockPos(MOON_X, MOON_Y, MOON_Z + 22);
    public static final Vec3d ALGO_BODY = new Vec3d(MOON_X - 30.5, MOON_Y + 1, MOON_Z - 25.5);
    public static final BlockPos CAPSULE = new BlockPos(MOON_X + 14, MOON_Y + 2, MOON_Z + 6);
}
