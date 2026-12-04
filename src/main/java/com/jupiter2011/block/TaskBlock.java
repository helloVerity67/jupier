package com.jupiter2011.block;

import com.jupiter2011.game.MissionManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** One block class for every interactive object of the ship. */
public class TaskBlock extends Block {
    public enum Kind { TOILET, TOOL_CRATE, SNACK_CRATE, DRINK, LOCKER, HATCH }

    public final Kind kind;

    public TaskBlock(Settings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && player instanceof ServerPlayerEntity sp) {
            MissionManager.onTaskBlock(sp, kind, pos);
        }
        return ActionResult.SUCCESS;
    }
}
