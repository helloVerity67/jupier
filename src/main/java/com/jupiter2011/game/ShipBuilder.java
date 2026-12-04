package com.jupiter2011.game;

import com.jupiter2011.ModContent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import static com.jupiter2011.game.Places.*;

/** Procedurally builds the giant ship: 48 rooms, corridors, task objects. Lights can be switched off (horror). */
public final class ShipBuilder {
    private ShipBuilder() {}

    private static final BlockState WALL = Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
    private static final BlockState BASE = Blocks.BLACK_CONCRETE.getDefaultState();
    private static final BlockState PILLAR = Blocks.IRON_BLOCK.getDefaultState();
    private static final BlockState FRAME = Blocks.IRON_BLOCK.getDefaultState();
    private static final BlockState HULL = Blocks.GRAY_CONCRETE.getDefaultState();
    private static final BlockState CEILING = Blocks.WHITE_CONCRETE.getDefaultState();
    private static final BlockState GLASS = Blocks.GLASS.getDefaultState();
    private static final BlockState LAMP_ON = Blocks.SEA_LANTERN.getDefaultState();
    private static final BlockState LAMP_OFF = Blocks.GRAY_CONCRETE.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    private static void set(ServerWorld w, int x, int y, int z, BlockState s) {
        w.setBlockState(new BlockPos(x, y, z), s, Block.NOTIFY_LISTENERS);
    }

    public static boolean isBuilt(ServerWorld w) {
        return w.getBlockState(MARKER).isOf(Blocks.BEDROCK);
    }

    public static void ensureBuilt(ServerWorld w) {
        if (!isBuilt(w)) build(w);
        MoonBuilder.ensureBuilt(w);
    }

    private static boolean[][] openE = new boolean[COLS][ROWS];
    private static boolean[][] openS = new boolean[COLS][ROWS];

    private static void computeDoors() {
        Random rnd = new Random(2011);
        openE = new boolean[COLS][ROWS];
        openS = new boolean[COLS][ROWS];
        boolean[][] vis = new boolean[COLS][ROWS];
        Deque<int[]> st = new ArrayDeque<>();
        st.push(new int[]{BRIDGE[0], BRIDGE[1]});
        vis[BRIDGE[0]][BRIDGE[1]] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!st.isEmpty()) {
            int[] cur = st.peek();
            int[] order = {0, 1, 2, 3};
            for (int i = 3; i > 0; i--) { int j = rnd.nextInt(i + 1); int t = order[i]; order[i] = order[j]; order[j] = t; }
            boolean moved = false;
            for (int o : order) {
                int nc = cur[0] + dirs[o][0], nr = cur[1] + dirs[o][1];
                if (nc < 0 || nr < 0 || nc >= COLS || nr >= ROWS || vis[nc][nr]) continue;
                carve(cur[0], cur[1], nc, nr);
                vis[nc][nr] = true;
                st.push(new int[]{nc, nr});
                moved = true;
                break;
            }
            if (!moved) st.pop();
        }
        for (int i = 0; i < 28; i++) { // extra doors = loops
            int c = rnd.nextInt(COLS), r = rnd.nextInt(ROWS);
            if (rnd.nextBoolean() && c + 1 < COLS) carve(c, r, c + 1, r);
            else if (r + 1 < ROWS) carve(c, r, c, r + 1);
        }
    }

    private static void carve(int c1, int r1, int c2, int r2) {
        if (c2 > c1) openE[c1][r1] = true;
        else if (c2 < c1) openE[c2][r2] = true;
        else if (r2 > r1) openS[c1][r1] = true;
        else openS[c2][r2] = true;
    }

    private static BlockState wallBlock(int ry, boolean door, int t, boolean outer, int idx) {
        if (outer) {
            if ((ry == 3 || ry == 4) && idx % 12 >= 4 && idx % 12 <= 8) return GLASS;
            return ry == 1 ? BASE : WALL;
        }
        if (door && ry <= 3 && t >= 5 && t <= 7) return null;
        if (door && ((ry <= 4 && (t == 4 || t == 8)) || (ry == 4 && t >= 4 && t <= 8))) return FRAME;
        return ry == 1 ? BASE : WALL;
    }

    private static void build(ServerWorld w) {
        computeDoors();
        int maxX = COLS * CELL, maxZ = ROWS * CELL;
        for (int x = 0; x <= maxX; x++) {
            for (int z = 0; z <= maxZ; z++) {
                boolean vl = x % CELL == 0, hl = z % CELL == 0;
                int lx = x % CELL, lz = z % CELL;
                set(w, x, FLOOR - 1, z, HULL);
                set(w, x, FLOOR, z, ((x / 3 + z / 3) % 2 == 0) ? Blocks.GRAY_CONCRETE.getDefaultState() : Blocks.SMOOTH_STONE.getDefaultState());
                boolean lamp = !vl && !hl && (lx == 3 || lx == 9) && (lz == 3 || lz == 9);
                set(w, x, CEIL, z, lamp ? LAMP_ON : CEILING);
                set(w, x, CEIL + 1, z, HULL);
                if (!vl && !hl) continue;
                for (int y = FLOOR + 1; y <= FLOOR + HEIGHT; y++) {
                    int ry = y - FLOOR;
                    BlockState s;
                    if (vl && hl) {
                        s = PILLAR;
                    } else if (vl) {
                        int c = x / CELL, r = z / CELL;
                        boolean outer = c == 0 || c == COLS;
                        if (!outer && isHall(c - 1, r) && isHall(c, r)) continue;
                        s = wallBlock(ry, !outer && openE[c - 1][r], lz, outer, z);
                    } else {
                        int c = x / CELL, r = z / CELL;
                        boolean outer = r == 0 || r == ROWS;
                        if (!outer && isHall(c, r - 1) && isHall(c, r)) continue;
                        s = wallBlock(ry, !outer && openS[c][r - 1], lx, outer, x);
                    }
                    if (s != null) set(w, x, y, z, s);
                }
            }
        }
        for (int c = 0; c < COLS; c++) for (int r = 0; r < ROWS; r++) decorate(w, c, r);
        set(w, MARKER.getX(), MARKER.getY(), MARKER.getZ(), Blocks.BEDROCK.getDefaultState());
    }

    /** Lights on (normal flight) or off (horror: only a faint glow in the centre of each room). */
    public static void setLit(ServerWorld w, boolean lit) {
        BlockState glow = Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 4);
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS; r++) {
                for (int lx : new int[]{3, 9}) for (int lz : new int[]{3, 9}) {
                    set(w, c * CELL + lx, CEIL, r * CELL + lz, lit ? LAMP_ON : LAMP_OFF);
                }
                set(w, c * CELL + 6, FLOOR + HEIGHT, r * CELL + 6, lit ? AIR : glow);
            }
        }
    }

    private static void put(ServerWorld w, int c, int r, int lx, int lz, int dy, BlockState s) {
        set(w, c * CELL + lx, FLOOR + 1 + dy, r * CELL + lz, s);
    }

    private static void decorate(ServerWorld w, int c, int r) {
        Random rnd = new Random(c * 31L + r * 977L + 5);
        BlockState barrel = Blocks.BARREL.getDefaultState();
        if (c == BATH[0] && r == BATH[1]) {
            set(w, TOILET.getX(), TOILET.getY(), TOILET.getZ(), ModContent.BROKEN_TOILET.getDefaultState());
            for (int i = 0; i < 4; i++) put(w, c, r, 2 + i * 2, 9, 0, Blocks.CAULDRON.getDefaultState());
            for (int i = 0; i < 7; i++) put(w, c, r, 5 + i, 1, 0, Blocks.IRON_BARS.getDefaultState());
        } else if (c == TOOLS[0] && r == TOOLS[1]) {
            set(w, TOOL_CRATE.getX(), TOOL_CRATE.getY(), TOOL_CRATE.getZ(), ModContent.TOOL_CRATE.getDefaultState());
            put(w, c, r, 9, 2, 0, Blocks.ANVIL.getDefaultState());
            put(w, c, r, 9, 5, 0, Blocks.SMITHING_TABLE.getDefaultState());
            put(w, c, r, 9, 8, 0, Blocks.GRINDSTONE.getDefaultState());
            put(w, c, r, 3, 9, 0, barrel);
        } else if (c == GALLEY[0] && r == GALLEY[1]) {
            set(w, SNACK_CRATE.getX(), SNACK_CRATE.getY(), SNACK_CRATE.getZ(), ModContent.SNACK_CRATE.getDefaultState());
            for (int i = 0; i < 5; i++) put(w, c, r, 6 + i, 10, 0, i % 2 == 0 ? Blocks.SMOKER.getDefaultState() : Blocks.CRAFTING_TABLE.getDefaultState());
        } else if (c == LOUNGE[0] && r == LOUNGE[1]) {
            set(w, DRINK.getX(), DRINK.getY(), DRINK.getZ(), ModContent.DRINK_DISPENSER.getDefaultState());
            for (int i = 0; i < 6; i++) { put(w, c, r, 2 + i, 10, 0, Blocks.BOOKSHELF.getDefaultState()); put(w, c, r, 2 + i, 10, 1, Blocks.BOOKSHELF.getDefaultState()); }
        } else if (c == CARGO[0] && r == CARGO[1]) {
            for (int i = 0; i < 8; i++) set(w, locker(i).getX(), locker(i).getY(), locker(i).getZ(), ModContent.LOCKER.getDefaultState());
            for (int i = 0; i < 5; i++) put(w, c, r, 3 + i * 2, 3, 0, barrel);
        } else if (c == ALGO_ROOM[0] && r == ALGO_ROOM[1]) {
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int dy = 0; dy < 2; dy++)
                put(w, c, r, 9 + dx, 9 + dz, dy, Blocks.IRON_BLOCK.getDefaultState()); // O Algo's vault
            put(w, c, r, 3, 3, 0, Blocks.RED_CARPET.getDefaultState());
        } else if (c == BRIDGE[0] && r == BRIDGE[1]) {
            for (int x = 2; x < 10; x++) { put(w, c, r, x, 10, 0, Blocks.BLACK_CONCRETE.getDefaultState()); put(w, c, r, x, 10, 1, x % 2 == 0 ? Blocks.BLUE_STAINED_GLASS.getDefaultState() : Blocks.LECTERN.getDefaultState()); }
        } else if (isHall(c, r)) {
            if (c == 6 && r == 4) for (int[] o : new int[][]{{3, 3}, {3, 9}}) for (int dy = 0; dy < 5; dy++) put(w, c, r, o[0], o[1], dy, Blocks.IRON_BLOCK.getDefaultState());
            if (c == 7 && r == 5) for (int[] o : new int[][]{{9, 9}, {9, 3}}) for (int dy = 0; dy < 5; dy++) put(w, c, r, o[0], o[1], dy, Blocks.IRON_BLOCK.getDefaultState());
        } else if (c == AIRLOCK[0] && r == AIRLOCK[1]) {
            for (int x = 4; x < 9; x++) put(w, c, r, x, 1, 0, Blocks.YELLOW_CONCRETE.getDefaultState());
        } else {
            switch (rnd.nextInt(5)) {
                case 0 -> { for (int i = 0; i < 6; i++) put(w, c, r, 2 + rnd.nextInt(8), 2 + rnd.nextInt(8), 0, barrel); }
                case 1 -> { for (int i = 0; i < 4; i++) { put(w, c, r, 2 + i * 2, 2, 0, Blocks.WHITE_CARPET.getDefaultState()); put(w, c, r, 2 + i * 2, 3, 0, Blocks.WHITE_CARPET.getDefaultState()); put(w, c, r, 2 + i * 2, 1, 0, Blocks.CHEST.getDefaultState()); } }
                case 2 -> { for (int i = 0; i < 7; i++) put(w, c, r, 2 + i, 10, 0, Blocks.BLACK_CONCRETE.getDefaultState()); put(w, c, r, 5, 10, 1, Blocks.LECTERN.getDefaultState()); }
                case 3 -> { for (int i = 0; i < 6; i++) put(w, c, r, 10, 2 + i, 0, Blocks.IRON_BARS.getDefaultState()); put(w, c, r, 9, 5, 0, Blocks.CAULDRON.getDefaultState()); }
                default -> { }
            }
        }
    }
}
