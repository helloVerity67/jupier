package com.jupiter2011.item;

import com.jupiter2011.entity.KeyEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Optional;

public final class GunUtil {
    private GunUtil() {}

    /** Hitscan shot. Only Keys can be hurt (no friendly fire). */
    public static void shoot(LivingEntity shooter, Vec3d from, Vec3d dir, float damage, double range) {
        if (!(shooter.getWorld() instanceof ServerWorld w)) return;
        Vec3d end = from.add(dir.multiply(range));
        BlockHitResult bhr = w.raycast(new RaycastContext(from, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, shooter));
        if (bhr.getType() != HitResult.Type.MISS) end = bhr.getPos();

        KeyEntity best = null;
        double bestD = Double.MAX_VALUE;
        Vec3d finalEnd = end;
        for (KeyEntity k : w.getEntitiesByClass(KeyEntity.class, new Box(from, end).expand(1.5), KeyEntity::isAlive)) {
            Optional<Vec3d> hit = k.getBoundingBox().expand(0.3).raycast(from, finalEnd);
            if (hit.isPresent()) {
                double d = from.squaredDistanceTo(hit.get());
                if (d < bestD) { bestD = d; best = k; }
            }
        }
        if (best != null) end = from.add(dir.multiply(Math.sqrt(bestD)));

        double len = from.distanceTo(end);
        Vec3d start = from.add(0, -0.15, 0);
        for (double t = 0.8; t < len; t += 0.7) {
            Vec3d p = start.add(dir.multiply(t));
            w.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        w.playSound(null, shooter.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS, 0.8f, 1.6f);

        if (best != null) {
            DamageSource src = shooter instanceof PlayerEntity pe
                    ? w.getDamageSources().playerAttack(pe) : w.getDamageSources().mobAttack(shooter);
            best.damage(src, damage);
            w.spawnParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 8, 0.2, 0.2, 0.2, 0.1);
        }
    }
}
