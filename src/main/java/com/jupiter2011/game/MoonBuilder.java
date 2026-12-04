package com.jupiter2011.game;

import com.jupiter2011.ModContent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Random;

import static com.jupiter2011.game.Places.*;

/** Moon of Jupiter: grey disc, the landed rocket, escape capsule, a giant Jupiter and a tiny Earth made of blocks. */
public final class MoonBuilder {
    private MoonBuilder() {}

    private static void set(ServerWorld w, int x, int y, int z, BlockState s) {
        w.setBlockState(new BlockPos(x, y, z), s, Block.NOTIFY_LISTENERS);
    }

    public static void ensureBuilt(ServerWorld w) {
        if (w.getBlockState(MOON_MARKER).isOf(Blocks.BEDROCK)) return;
        Random rnd = new Random(2011);
        int R = 56;
        BlockState[] ground = {Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), Blocks.TUFF.getDefaultState(),
                Blocks.ANDESITE.getDefaultState(), Blocks.GRAY_CONCRETE.getDefaultState()};
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            if (dx * dx + dz * dz > R * R) continue;
            int h = (int) ((Math.abs(dx * 31 + dz * 17) % 7) / 5); // 0..1 tiny bumps
            for (int y = MOON_Y - 3; y <= MOON_Y + h; y++) {
                set(w, MOON_X + dx, y, MOON_Z + dz, ground[(dx * 7 + dz * 13 + y * 3 & 0x7fffffff) % ground.length]);
            }
        }
        for (int i = 0; i < 14; i++) { // craters
            int cx = rnd.nextInt(80) - 40, cz = rnd.nextInt(60) - 50, cr = 3 + rnd.nextInt(4);
            for (int dx = -cr; dx <= cr; dx++) for (int dz = -cr; dz <= cr; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= cr - 1) { set(w, MOON_X + cx + dx, MOON_Y, MOON_Z + cz + dz, Blocks.AIR.getDefaultState()); }
                else if (d <= cr) { set(w, MOON_X + cx + dx, MOON_Y + 1, MOON_Z + cz + dz, Blocks.GRAY_CONCRETE.getDefaultState()); }
            }
        }
        // flatten the landing area, rocket + capsule
        for (int dx = -14; dx <= 20; dx++) for (int dz = 0; dz <= 36; dz++) {
            for (int y = MOON_Y + 1; y <= MOON_Y + 3; y++) set(w, MOON_X + dx, y, MOON_Z + dz, Blocks.AIR.getDefaultState());
            set(w, MOON_X + dx, MOON_Y, MOON_Z + dz, Blocks.LIGHT_GRAY_CONCRETE.getDefaultState());
        }
        RocketBuilder.build(w, MOON_ROCKET, false);
        int px = CAPSULE.getX(), py = CAPSULE.getY(), pz = CAPSULE.getZ();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockState s = Blocks.IRON_BLOCK.getDefaultState();
            if (dx == 0 && dy == 0 && dz == 0) s = Blocks.AIR.getDefaultState();
            else if (dy == 0 && (dx != 0 || dz != 0) && Math.abs(dx) + Math.abs(dz) == 1 && dz != -1) s = Blocks.GLASS.getDefaultState();
            set(w, px + dx, py + dy, pz + dz, s);
        }
        set(w, px, py, pz - 1, ModContent.ESCAPE_HATCH.getDefaultState());
        set(w, px, py + 2, pz, Blocks.REDSTONE_LAMP.getDefaultState());

        // Jupiter: vertical disc facing the moon (plane z = MOON_Z - 140)
        BlockState[] bands = {Blocks.WHITE_CONCRETE.getDefaultState(), Blocks.ORANGE_CONCRETE.getDefaultState(),
                Blocks.BROWN_CONCRETE.getDefaultState(), Blocks.ORANGE_CONCRETE.getDefaultState(),
                Blocks.YELLOW_CONCRETE.getDefaultState(), Blocks.WHITE_CONCRETE.getDefaultState(),
                Blocks.RED_TERRACOTTA.getDefaultState(), Blocks.BROWN_CONCRETE.getDefaultState(),
                Blocks.ORANGE_CONCRETE.getDefaultState(), Blocks.WHITE_CONCRETE.getDefaultState(),
                Blocks.ORANGE_CONCRETE.getDefaultState(), Blocks.BROWN_CONCRETE.getDefaultState(),
                Blocks.YELLOW_CONCRETE.getDefaultState()};
        int jr = 70, jy = 150, jz = MOON_Z - 140;
        for (int dx = -jr; dx <= jr; dx++) for (int dy = -jr; dy <= jr; dy++) {
            if (dx * dx + dy * dy > jr * jr) continue;
            double warped = dy + Math.sin(dx * 0.09) * 3.0;
            int band = Math.floorMod((int) Math.floor((warped + jr) / (2.0 * jr / bands.length)), bands.length);
            BlockState s = bands[band];
            double ex = (dx - 25) / 13.0, ey = (dy + 18) / 7.5;
            if (ex * ex + ey * ey < 1.0) s = Blocks.RED_CONCRETE.getDefaultState(); // Great Red Spot
            set(w, MOON_X + dx, jy + dy, jz, s);
        }
        // Earth
        int er = 6, ey0 = 135, ez = MOON_Z - 120, ex0 = MOON_X - 45;
        for (int dx = -er; dx <= er; dx++) for (int dy = -er; dy <= er; dy++) {
            if (dx * dx + dy * dy > er * er) continue;
            int hsh = Math.floorMod(dx * 73 + dy * 151, 7);
            BlockState s = hsh < 3 ? Blocks.BLUE_CONCRETE.getDefaultState() : hsh < 5 ? Blocks.LIME_CONCRETE.getDefaultState()
                    : hsh == 5 ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.CYAN_CONCRETE.getDefaultState();
            set(w, ex0 + dx, ey0 + dy, ez, s);
        }
        set(w, MOON_MARKER.getX(), MOON_MARKER.getY(), MOON_MARKER.getZ(), Blocks.BEDROCK.getDefaultState());
    }
}
