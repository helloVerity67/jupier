package com.jupiter2011.entity;

import com.jupiter2011.ModContent;
import com.jupiter2011.game.Dialogues;
import com.jupiter2011.game.MissionManager;
import com.jupiter2011.item.GunUtil;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.List;

/** The five astronauts. One entity class, the role decides skin, name and dialogue. */
public class CrewMemberEntity extends PathAwareEntity {
    public enum Role {
        CASEOH("Case O.", 1.25f),
        FORREST("Forrest Waldron", 1.0f),
        SPEED("Darren Watkins Jr.", 1.0f),
        ALGO("O Algo", 1.0f),
        JOE("Joe Bartolozzi", 1.0f);

        public final String displayName;
        public final float scale;

        Role(String n, float s) { displayName = n; scale = s; }

        public static Role byId(int i) {
            Role[] v = values();
            return v[Math.floorMod(i, v.length)];
        }
    }

    private static final TrackedData<Integer> ROLE = DataTracker.registerData(CrewMemberEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DEAD_POSE = DataTracker.registerData(CrewMemberEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public boolean followsPlayer;
    public boolean armed;
    private boolean mortal;
    public int guideTicks;
    public Vec3d guideTarget;
    public int cryTicks;
    private int shootCd = 40;

    public CrewMemberEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ROLE, 0);
        builder.add(DEAD_POSE, false);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new GuideGoal());
        goalSelector.add(2, new FollowGoal());
        goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        goalSelector.add(6, new LookAroundGoal(this));
    }

    public Role getRole() { return Role.byId(dataTracker.get(ROLE)); }

    public void setRole(Role r) {
        dataTracker.set(ROLE, r.ordinal());
        setCustomName(Text.literal(r.displayName).formatted(Formatting.WHITE));
        setCustomNameVisible(true);
    }

    public boolean isDeadPose() { return dataTracker.get(DEAD_POSE); }

    public void setDeadPose(boolean b) {
        dataTracker.set(DEAD_POSE, b);
        if (b) setAiDisabled(true);
    }

    public boolean isMortal() { return mortal; }
    public void setMortal(boolean m) { mortal = m; }

    public void setArmed(boolean a) {
        armed = a;
        equipStack(EquipmentSlot.MAINHAND, a ? new ItemStack(ModContent.SPACE_GUN) : ItemStack.EMPTY);
    }

    public void guideTo(Vec3d target, int ticks) {
        guideTarget = target;
        guideTicks = ticks;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!mortal) return false;
        return super.damage(source, amount);
    }

    @Override
    public boolean isPushable() { return !isDeadPose() && super.isPushable(); }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!getWorld().isClient && hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity sp && !isDeadPose()) {
            Dialogues.open(sp, this);
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient || !(getWorld() instanceof ServerWorld sw)) return;

        if (cryTicks > 0) {
            cryTicks--;
            if (age % 2 == 0) {
                sw.spawnParticles(ParticleTypes.FALLING_WATER, getX() - 0.15, getEyeY() - 0.1, getZ(), 1, 0.05, 0, 0.1, 0);
                sw.spawnParticles(ParticleTypes.FALLING_WATER, getX() + 0.15, getEyeY() - 0.1, getZ(), 1, 0.05, 0, 0.1, 0);
            }
        }
        if (guideTicks > 0) guideTicks--;

        // Case O. greets players walking into the rocket (overworld)
        if (getRole() == Role.CASEOH && age % 20 == 0 && !followsPlayer && !isDeadPose()
                && MissionManager.current == null) {
            ServerPlayerEntity near = (ServerPlayerEntity) sw.getClosestPlayer(this, 5.0);
            if (near != null) Dialogues.greet(near, this);
        }

        if (armed && followsPlayer && --shootCd <= 0) {
            shootCd = 25 + random.nextInt(20);
            tryShoot(sw);
        }
    }

    private void tryShoot(ServerWorld sw) {
        List<KeyEntity> keys = sw.getEntitiesByClass(KeyEntity.class, getBoundingBox().expand(14.0),
                k -> k.isAlive() && canSee(k));
        KeyEntity target = null;
        double best = Double.MAX_VALUE;
        for (KeyEntity k : keys) {
            double d = squaredDistanceTo(k);
            if (d < best) { best = d; target = k; }
        }
        if (target == null) return;
        Vec3d from = getEyePos();
        Vec3d to = target.getPos().add(0, target.getHeight() / 2.0, 0);
        Vec3d dir = to.subtract(from).normalize();
        if (random.nextFloat() > 0.45f) { // he misses sometimes
            dir = dir.add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.5).normalize();
        }
        lookAtEntity(target, 40f, 40f);
        GunUtil.shoot(this, from, dir, 4.0f + random.nextInt(4), 24.0);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Role", dataTracker.get(ROLE));
        nbt.putBoolean("DeadPose", isDeadPose());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setRole(Role.byId(nbt.getInt("Role")));
        if (nbt.getBoolean("DeadPose")) setDeadPose(true);
    }

    private PlayerEntity missionPlayer() {
        PlayerEntity p = getWorld().getClosestPlayer(this, 60.0);
        return p;
    }

    private class FollowGoal extends Goal {
        FollowGoal() { setControls(EnumSet.of(Control.MOVE)); }

        @Override public boolean canStart() { return followsPlayer && guideTicks <= 0 && missionPlayer() != null; }
        @Override public boolean shouldContinue() { return canStart(); }

        @Override
        public void tick() {
            PlayerEntity p = missionPlayer();
            if (p == null) return;
            double d = squaredDistanceTo(p);
            if (d > 400.0) {
                refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), getYaw(), 0f);
                getNavigation().stop();
            } else if (d > 9.0) {
                getNavigation().startMovingTo(p, 1.2);
            } else if (d < 4.0) {
                getNavigation().stop();
            }
        }
    }

    private class GuideGoal extends Goal {
        GuideGoal() { setControls(EnumSet.of(Control.MOVE)); }

        @Override public boolean canStart() { return guideTicks > 0 && guideTarget != null; }
        @Override public boolean shouldContinue() { return canStart(); }

        @Override
        public void tick() {
            if (squaredDistanceTo(guideTarget) < 9.0) {
                guideTicks = 0;
                getNavigation().stop();
            } else if (getNavigation().isIdle()) {
                getNavigation().startMovingTo(guideTarget.x, guideTarget.y, guideTarget.z, 1.15);
            }
        }
    }
}
