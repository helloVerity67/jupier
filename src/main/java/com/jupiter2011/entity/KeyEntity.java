package com.jupiter2011.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * The evil Keys. Tiers: yellow (weakest) > blue > red > giant red > boss.
 * Extends PathAwareEntity + Monster (not HostileEntity) so they do not vanish on Peaceful.
 */
public class KeyEntity extends PathAwareEntity implements Monster {
    public enum Tier {
        YELLOW("key_yellow", 6.0, 0.23, 2.0, 1.0),
        BLUE("key_blue", 20.0, 0.27, 3.0, 1.15),
        RED("key_red", 36.0, 0.30, 5.0, 1.3),
        GIANT_RED("key_red", 260.0, 0.28, 9.0, 3.2),
        BOSS("key_boss", 380.0, 0.33, 10.0, 3.0);

        public final String texture;
        public final double health, speed, damage, scale;

        Tier(String t, double h, double s, double d, double sc) {
            texture = t; health = h; speed = s; damage = d; scale = sc;
        }

        public static Tier byId(int i) {
            Tier[] v = values();
            return v[Math.floorMod(i, v.length)];
        }
    }

    private static final TrackedData<Integer> TIER = DataTracker.registerData(KeyEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public KeyEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.23)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(TIER, 0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        targetSelector.add(2, new ActiveTargetGoal<>(this, CrewMemberEntity.class, 10, true, false,
                e -> e instanceof CrewMemberEntity c && c.isMortal()));
    }

    public Tier getTier() { return Tier.byId(dataTracker.get(TIER)); }

    public void setTier(Tier t) {
        dataTracker.set(TIER, t.ordinal());
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(t.health);
        getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(t.speed);
        getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(t.damage);
        getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(t.scale);
        setHealth((float) t.health);
        if (t == Tier.GIANT_RED) setCustomName(Text.literal("Giant Key").formatted(Formatting.DARK_RED));
        if (t == Tier.BOSS) setCustomName(Text.literal("The Key").formatted(Formatting.DARK_RED, Formatting.BOLD));
        setCustomNameVisible(t.ordinal() >= Tier.GIANT_RED.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && age % 100 == 0 && random.nextInt(3) == 0) {
            for (PlayerEntity p : getWorld().getPlayers()) {
                if (p instanceof ServerPlayerEntity sp && squaredDistanceTo(sp) < 22 * 22) {
                    sp.sendMessage(Text.literal("Keys... keys... keys... O algo...").formatted(Formatting.GOLD, Formatting.ITALIC), true);
                }
            }
        }
    }

    @Override public SoundEvent getAmbientSound() { return SoundEvents.ENTITY_VEX_AMBIENT; }
    @Override public SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENTITY_VEX_HURT; }
    @Override public SoundEvent getDeathSound() { return SoundEvents.ENTITY_VEX_DEATH; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Tier", dataTracker.get(TIER));
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        dataTracker.set(TIER, nbt.getInt("Tier"));
    }
}
