package com.jupiter2011.game;

import com.jupiter2011.ModContent;
import com.jupiter2011.entity.CrewMemberEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.WorldAccess;

/** The GIGANTIC rocket (60 blocks tall, radius 7, 4 fins). Used in the overworld and on the moon. */
public final class RocketBuilder {
    private RocketBuilder() {}

    public static final int H = 60, R = 7;

    private static void set(WorldAccess w, int x, int y, int z, BlockState s) {
        w.setBlockState(new BlockPos(x, y, z), s, Block.NOTIFY_LISTENERS);
    }

    /** base = centre of the pad at ground level (y = floor of the boarding deck). */
    public static void build(WorldAccess w, BlockPos base, boolean carve) {
        int cx = base.getX(), y0 = base.getY(), cz = base.getZ();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState white = Blocks.WHITE_CONCRETE.getDefaultState();
        BlockState red = Blocks.RED_CONCRETE.getDefaultState();
        BlockState black = Blocks.BLACK_CONCRETE.getDefaultState();
        BlockState iron = Blocks.IRON_BLOCK.getDefaultState();

        // pad + foundation + clearing
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 10.3) continue;
                int x = cx + dx, z = cz + dz;
                set(w, x, y0, z, d < 5.5 ? Blocks.SMOOTH_STONE.getDefaultState() : Blocks.STONE_BRICKS.getDefaultState());
                for (int y = y0 - 1; y >= y0 - 12; y--) {
                    BlockState cur = w.getBlockState(new BlockPos(x, y, z));
                    if (cur.isAir() || !cur.getFluidState().isEmpty() || cur.isReplaceable()) set(w, x, y, z, Blocks.COBBLESTONE.getDefaultState());
                    else break;
                }
                if (carve) {
                    int top = d <= 8.5 ? y0 + H : y0 + 6;
                    for (int y = y0 + 1; y <= top; y++) {
                        if (!w.getBlockState(new BlockPos(x, y, z)).isAir()) set(w, x, y, z, air);
                    }
                }
            }
        }

        // shell
        for (int y = 1; y <= H; y++) {
            double r = (y <= H - 14) ? R : Math.max(0.6, R * (H - y) / 14.0);
            int ir = (int) Math.ceil(r) + 1;
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    boolean shell = d <= r + 0.5 && (d > r - 1.5 || r < 2);
                    if (!shell) continue;
                    BlockState s = white;
                    if (y % 20 <= 1) s = red;
                    else if (y % 20 == 10) s = black;
                    if (y > H - 14) s = (y % 4 < 2) ? red : white;
                    if (y % 12 >= 6 && y % 12 <= 7 && y < H - 16 && d > R - 1 && (dx == 0 || dz == 0)) s = Blocks.GLASS.getDefaultState();
                    set(w, cx + dx, y0 + y, cz + dz, s);
                }
            }
        }

        // floors, ladder, lamps
        for (int fy = 12; fy <= 48; fy += 12) {
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                if (Math.sqrt(dx * dx + dz * dz) > 5.4) continue;
                if (dx == 5 && dz == 0) continue; // ladder hole
                BlockState s = iron;
                if ((Math.abs(dx) == 3 && dz == 0) || (dx == 0 && Math.abs(dz) == 3)) s = Blocks.SEA_LANTERN.getDefaultState();
                set(w, cx + dx, y0 + fy, cz + dz, s);
            }
        }
        for (int y = 1; y <= 47 + 1; y++) {
            set(w, cx + 5, y0 + y, cz, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST));
        }
        for (int[] o : new int[][]{{-3, 0}, {3, 0}, {0, -3}, {0, 3}}) set(w, cx + o[0], y0, cz + o[1], Blocks.SEA_LANTERN.getDefaultState());

        // entrance (south = +z), 3 wide, 3 high
        for (int dx = -1; dx <= 1; dx++) for (int dz = 4; dz <= 8; dz++) for (int y = 1; y <= 3; y++) {
            set(w, cx + dx, y0 + y, cz + dz, air);
        }
        for (int dx = -2; dx <= 2; dx++) set(w, cx + dx, y0 + 4, cz + 7, Blocks.YELLOW_CONCRETE.getDefaultState());

        // fins
        for (int y = 1; y <= 10; y++) {
            int len = Math.round(9 - 0.8f * y);
            for (int i = 0; i < len; i++) {
                int d = R + 1 + i;
                set(w, cx + d, y0 + y, cz, red);
                set(w, cx - d, y0 + y, cz, red);
                set(w, cx, y0 + y, cz + d, red);
                set(w, cx, y0 + y, cz - d, red);
            }
        }
    }

    /** The five crew members waiting on the boarding deck. */
    public static void spawnCrew(ServerWorld w, BlockPos base) {
        int cx = base.getX(), y = base.getY() + 1, cz = base.getZ();
        place(w, CrewMemberEntity.Role.CASEOH, cx + 0.5, y, cz + 3.5, 0f);
        place(w, CrewMemberEntity.Role.FORREST, cx - 2.5, y, cz - 0.5, -90f);
        place(w, CrewMemberEntity.Role.SPEED, cx + 3.5, y, cz - 0.5, 90f);
        place(w, CrewMemberEntity.Role.ALGO, cx - 2.5, y, cz - 3.5, -45f);
        place(w, CrewMemberEntity.Role.JOE, cx + 2.5, y, cz - 3.5, 45f);
    }

    private static void place(ServerWorld w, CrewMemberEntity.Role role, double x, double y, double z, float yaw) {
        CrewMemberEntity e = ModContent.CREW.create(w);
        if (e == null) return;
        e.setRole(role);
        e.refreshPositionAndAngles(x, y, z, yaw, 0f);
        w.spawnEntity(e);
    }
}
