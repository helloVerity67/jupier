package com.jupiter2011.worldgen;

import com.jupiter2011.Jupiter2011Mod;
import com.jupiter2011.game.RocketBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** Places the giant rocket with the crew inside. */
public class RocketFeature extends Feature<DefaultFeatureConfig> {
    public RocketFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> ctx) {
        StructureWorldAccess world = ctx.getWorld();
        BlockPos o = ctx.getOrigin();
        int cx = (o.getX() & ~15) + 8, cz = (o.getZ() & ~15) + 8;
        int sum = 0;
        int[][] samples = {{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}};
        for (int[] s : samples) {
            int y = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, cx + s[0], cz + s[1]);
            if (!world.getFluidState(new BlockPos(cx + s[0], y - 1, cz + s[1])).isEmpty()) return false;
            sum += y;
        }
        int y0 = Math.round(sum / 5f);
        if (y0 < 62 || y0 > 200) return false;
        BlockPos base = new BlockPos(cx, y0, cz);
        RocketBuilder.build(world, base, true);
        ServerWorld sw = world.toServerWorld();
        RocketBuilder.spawnCrew(sw, base);
        record(sw, base);
        return true;
    }

    public static void record(ServerWorld sw, BlockPos base) {
        Jupiter2011Mod.LOGGER.info("[Jupiter2011] Rocket at {} {} {}", base.getX(), base.getY(), base.getZ());
        try {
            Path f = sw.getServer().getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("jupiter2011_rockets.txt");
            Files.writeString(f, base.getX() + " " + base.getY() + " " + base.getZ() + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
