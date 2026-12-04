package com.jupiter2011.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Infinite ammo, short cooldown. */
public class SpaceGunItem extends Item {
    public SpaceGunItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity sp) {
            float dmg = 4.0f + world.random.nextInt(4); // 4-7: yellow keys die in 1-2 shots
            GunUtil.shoot(sp, sp.getEyePos(), sp.getRotationVec(1.0f), dmg, 40.0);
            sp.getItemCooldownManager().set(this, 14);
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
