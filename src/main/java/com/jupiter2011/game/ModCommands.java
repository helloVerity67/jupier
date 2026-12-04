package com.jupiter2011.game;

import com.jupiter2011.worldgen.RocketFeature;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * /jupiter2011 dialog <key>   (used by the clickable chat buttons)
 * /jupiter2011 rocket          (op) build a rocket with crew at your position
 * /jupiter2011 locate          (op) list rockets generated in this world
 * /jupiter2011 admin land      (op) finish the trip instantly
 * /jupiter2011 admin abort     (op) abort the running mission
 */
public final class ModCommands {
    private ModCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("jupiter2011")
                        .then(CommandManager.literal("dialog")
                                .then(CommandManager.argument("key", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                            Dialogues.handle(p, StringArgumentType.getString(ctx, "key"));
                                            return 1;
                                        })))
                        .then(CommandManager.literal("rocket")
                                .requires(s -> s.hasPermissionLevel(2))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    ServerWorld w = p.getServerWorld();
                                    BlockPos pp = p.getBlockPos().add(0, 0, -16);
                                    int y = w.getTopY(Heightmap.Type.WORLD_SURFACE_WG, pp.getX(), pp.getZ());
                                    BlockPos base = new BlockPos(pp.getX(), y, pp.getZ());
                                    RocketBuilder.build(w, base, true);
                                    RocketBuilder.spawnCrew(w, base);
                                    RocketFeature.record(w, base);
                                    ctx.getSource().sendFeedback(() -> Text.literal("Rocket built 16 blocks north of you."), true);
                                    return 1;
                                }))
                        .then(CommandManager.literal("locate")
                                .requires(s -> s.hasPermissionLevel(2))
                                .executes(ctx -> {
                                    Path f = ctx.getSource().getServer().getSavePath(WorldSavePath.ROOT).resolve("jupiter2011_rockets.txt");
                                    String txt;
                                    try {
                                        txt = Files.exists(f) ? Files.readString(f) : "";
                                    } catch (Exception e) {
                                        txt = "";
                                    }
                                    String out = txt.isBlank() ? "No rockets generated yet. Explore, or use /jupiter2011 rocket." : "Rockets (x y z):\n" + txt;
                                    ctx.getSource().sendFeedback(() -> Text.literal(out), false);
                                    return 1;
                                }))
                        .then(CommandManager.literal("admin")
                                .requires(s -> s.hasPermissionLevel(2))
                                .then(CommandManager.literal("land").executes(ctx -> {
                                    MissionManager.adminLand(ctx.getSource().getPlayerOrThrow());
                                    return 1;
                                }))
                                .then(CommandManager.literal("abort").executes(ctx -> {
                                    MissionManager.adminAbort(ctx.getSource().getPlayerOrThrow());
                                    return 1;
                                })))));
    }
}
