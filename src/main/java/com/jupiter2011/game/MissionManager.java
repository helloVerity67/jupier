package com.jupiter2011.game;

import com.jupiter2011.ModContent;
import com.jupiter2011.block.TaskBlock;
import com.jupiter2011.entity.CrewMemberEntity;
import com.jupiter2011.entity.CrewMemberEntity.Role;
import com.jupiter2011.entity.GubbyEntity;
import com.jupiter2011.entity.KeyEntity;
import com.jupiter2011.entity.KeyEntity.Tier;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import static com.jupiter2011.game.Places.*;

/** The whole story, driven by a state machine that ticks once per server tick. */
public final class MissionManager {
    private MissionManager() {}

    public enum Phase {
        TRIP, MOON_VIEW, FIND_FORREST, FORREST_SCENE, FIND_SPEED, FIND_JOE, JOE_SCENE, MINIBOSS,
        ESCAPE_SCENE, MOON_WALK, ALGO_SCENE, BOSS, FLEE, EARTH
    }

    private static MinecraftServer server;
    public static Mission current;

    // =====================================================================================
    // init & events
    // =====================================================================================
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; current = null; });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { current = null; server = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> tick());

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, src, amount) -> {
            Mission m = current;
            if (m == null) return true;
            if (entity instanceof ServerPlayerEntity p && p.getUuid().equals(m.playerId) && inSpace(p)) {
                p.setHealth(p.getMaxHealth());
                if (m.pendingFail == null) m.pendingFail = "The Keys overwhelmed you.";
                return false;
            }
            if (entity instanceof CrewMemberEntity c && c.getRole() == Role.SPEED && c.isMortal() && m.pendingFail == null) {
                m.pendingFail = "Darren Watkins Jr. didn't make it. Without him, the mission is lost.";
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, src, amount) -> {
            Mission m = current;
            if (m != null && entity instanceof ServerPlayerEntity p && p.getUuid().equals(m.playerId)
                    && (m.frozen || m.pendingFail != null)) return false;
            return true;
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> !world.getRegistryKey().equals(ModContent.SPACE));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.getRegistryKey().equals(ModContent.SPACE) && player.getStackInHand(hand).getItem() instanceof BlockItem)
                return ActionResult.FAIL;
            return ActionResult.PASS;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, srv) -> onJoin(handler.player));
    }

    private static void onJoin(ServerPlayerEntity p) {
        Mission m = current;
        boolean mine = m != null && m.playerId.equals(p.getUuid());
        if (!mine) {
            stripGear(p);
            if (inSpace(p)) {
                ServerWorld ow = p.getServer().getOverworld();
                BlockPos sp = ow.getSpawnPos();
                p.teleport(ow, sp.getX() + 0.5, sp.getY() + 1, sp.getZ() + 0.5, 0f, 0f);
            }
        } else if (m.bar != null) {
            m.bar.addPlayer(p);
        }
    }

    // =====================================================================================
    // small helpers
    // =====================================================================================
    static boolean inSpace(ServerPlayerEntity p) { return p.getWorld().getRegistryKey().equals(ModContent.SPACE); }

    public static Mission activeFor(ServerPlayerEntity p) {
        Mission m = current;
        return (m != null && m.playerId.equals(p.getUuid()) && inSpace(p)) ? m : null;
    }

    private static ServerWorld space() { return server == null ? null : server.getWorld(ModContent.SPACE); }

    private static ServerPlayerEntity player() {
        return (server == null || current == null) ? null : server.getPlayerManager().getPlayer(current.playerId);
    }

    private static Entity ent(UUID id) {
        ServerWorld w = space();
        return (w == null || id == null) ? null : w.getEntity(id);
    }

    private static CrewMemberEntity crew(UUID id) { return ent(id) instanceof CrewMemberEntity c ? c : null; }

    private static void speak(String who, String line) {
        ServerPlayerEntity p = player();
        if (p != null) Dialogues.say(p, who, line);
    }

    private static void narrate(String line) {
        ServerPlayerEntity p = player();
        if (p != null) p.sendMessage(Text.literal("* " + line + " *").formatted(Formatting.GRAY, Formatting.ITALIC), false);
    }

    private static void title(String t, String sub, Formatting color, int in, int stay, int out) {
        ServerPlayerEntity p = player();
        if (p == null) return;
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(in, stay, out));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(sub).formatted(Formatting.GRAY)));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(t).formatted(color)));
    }

    private static void blackout(ServerPlayerEntity p, int ticks) {
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, ticks, 0, false, false, false));
    }

    private static void sound(ServerWorld w, Vec3d pos, SoundEvent s, float vol, float pitch) {
        w.playSound(null, BlockPos.ofFloored(pos), s, SoundCategory.MASTER, vol, pitch);
    }

    private static void freeze(ServerPlayerEntity p, Vec3d lookAt) {
        Mission m = current;
        m.frozen = true;
        m.frozenPos = p.getPos();
        m.frozenYaw = p.getYaw();
        m.frozenPitch = p.getPitch();
        if (lookAt != null) lookFrozen(p, lookAt);
    }

    private static void lookFrozen(ServerPlayerEntity p, Vec3d target) {
        Mission m = current;
        double dx = target.x - p.getX(), dz = target.z - p.getZ(), dy = target.y - p.getEyeY();
        m.frozenYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        m.frozenPitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        p.networkHandler.requestTeleport(m.frozenPos.x, m.frozenPos.y, m.frozenPos.z, m.frozenYaw, m.frozenPitch);
    }

    private static void unfreeze() { current.frozen = false; }

    private static Vec3d spotNear(ServerWorld w, Vec3d c, double min, double max) {
        for (int i = 0; i < 25; i++) {
            double a = w.random.nextDouble() * Math.PI * 2, d = min + w.random.nextDouble() * (max - min);
            double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d;
            BlockPos bp = BlockPos.ofFloored(x, c.y, z);
            if (w.getBlockState(bp).isAir() && w.getBlockState(bp.up()).isAir() && w.getBlockState(bp.up(2)).isAir()
                    && !w.getBlockState(bp.down()).isAir()) {
                return new Vec3d(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5);
            }
        }
        return null;
    }

    private static KeyEntity spawnKey(ServerWorld w, Tier t, Vec3d pos) {
        if (pos == null) return null;
        KeyEntity k = ModContent.KEY.create(w);
        if (k == null) return null;
        k.setTier(t);
        k.refreshPositionAndAngles(pos.x, pos.y, pos.z, w.random.nextFloat() * 360f, 0f);
        w.spawnEntity(k);
        return k;
    }

    private static CrewMemberEntity spawnCrew(ServerWorld w, Role r, Vec3d pos, float yaw) {
        w.getChunk(BlockPos.ofFloored(pos));
        CrewMemberEntity e = ModContent.CREW.create(w);
        e.setRole(r);
        e.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0f);
        w.spawnEntity(e);
        return e;
    }

    private static void moveEntity(Entity e, Vec3d pos) {
        if (e == null) return;
        e.getWorld().getChunk(BlockPos.ofFloored(pos));
        e.refreshPositionAndAngles(pos.x, pos.y, pos.z, e.getYaw(), 0f);
        if (e instanceof MobEntity me) me.getNavigation().stop();
    }

    private static void discard(UUID id) {
        Entity e = ent(id);
        if (e != null) e.discard();
    }

    // ---- gear ----
    private static boolean isMissionItem(Item i) {
        return i == ModContent.SPACE_GUN || i == ModContent.SPACE_RATION || i == ModContent.WRENCH
                || i == ModContent.PLUNGER || i == ModContent.GUBBY_SNACK || i == ModContent.GUBBY_DRINK
                || i == ModContent.SAFE_KEY || i == ModContent.SPACE_HELMET || i == ModContent.SPACE_CHESTPLATE
                || i == ModContent.SPACE_LEGGINGS || i == ModContent.SPACE_BOOTS;
    }

    public static boolean hasItem(ServerPlayerEntity p, Item item) { return p.getInventory().count(item) > 0; }

    public static void stripGear(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (isMissionItem(p.getInventory().getStack(i).getItem())) p.getInventory().setStack(i, ItemStack.EMPTY);
        }
    }

    private static void removeOne(ServerPlayerEntity p, Item item) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(item)) { s.decrement(1); return; }
        }
    }

    private static void wearSuit(ServerPlayerEntity p) {
        if (!p.getEquippedStack(EquipmentSlot.HEAD).isOf(ModContent.SPACE_HELMET)) p.equipStack(EquipmentSlot.HEAD, new ItemStack(ModContent.SPACE_HELMET));
        if (!p.getEquippedStack(EquipmentSlot.CHEST).isOf(ModContent.SPACE_CHESTPLATE)) p.equipStack(EquipmentSlot.CHEST, new ItemStack(ModContent.SPACE_CHESTPLATE));
        if (!p.getEquippedStack(EquipmentSlot.LEGS).isOf(ModContent.SPACE_LEGGINGS)) p.equipStack(EquipmentSlot.LEGS, new ItemStack(ModContent.SPACE_LEGGINGS));
        if (!p.getEquippedStack(EquipmentSlot.FEET).isOf(ModContent.SPACE_BOOTS)) p.equipStack(EquipmentSlot.FEET, new ItemStack(ModContent.SPACE_BOOTS));
        // the suit can't be taken off: delete any copies that end up in the inventory
        for (int i = 0; i < 36; i++) {
            Item it = p.getInventory().getStack(i).getItem();
            if (it == ModContent.SPACE_HELMET || it == ModContent.SPACE_CHESTPLATE || it == ModContent.SPACE_LEGGINGS || it == ModContent.SPACE_BOOTS)
                p.getInventory().setStack(i, ItemStack.EMPTY);
        }
    }

    // =====================================================================================
    // starting the mission
    // =====================================================================================
    public static void tryStart(ServerPlayerEntity p) {
        if (current != null) {
            p.sendMessage(Text.literal(current.playerId.equals(p.getUuid()) ? "You are already on a mission." : "Another crew is on a mission right now. Please wait.").formatted(Formatting.RED), false);
            return;
        }
        ServerWorld space = p.getServer().getWorld(ModContent.SPACE);
        if (space == null) {
            p.sendMessage(Text.literal("The space dimension is missing! Is the mod's data pack loaded?").formatted(Formatting.RED), false);
            return;
        }
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!p.getEquippedStack(s).isEmpty()) {
                Dialogues.say(p, "Case O.", "Take off your armor first, rookie. The space suit won't fit over it! Then come back and click me again.");
                return;
            }
        }
        if (p.getServerWorld().getDifficulty() == Difficulty.PEACEFUL) {
            p.sendMessage(Text.literal("Tip: on Peaceful the Keys cannot hurt you. Use Easy or higher for the real experience.").formatted(Formatting.YELLOW), false);
        }
        server = p.getServer();
        cleanupWorld();
        ShipBuilder.ensureBuilt(space);
        ShipBuilder.setLit(space, true);

        Mission m = new Mission(p.getUuid());
        current = m;
        m.returnDim = p.getServerWorld().getRegistryKey();
        m.returnPos = p.getPos();
        m.returnYaw = p.getYaw();
        m.realLocker = space.random.nextInt(8);
        blackout(p, 60);
        title("LAUNCH", "Jupiter 2011", Formatting.GOLD, 5, 40, 10);
        m.schedule(30, MissionManager::beginTrip);
    }

    private static void beginTrip() {
        Mission m = current;
        ServerPlayerEntity p = player();
        ServerWorld w = space();
        if (p == null || w == null) return;
        Vec3d bridge = center(BRIDGE);
        p.teleport(w, bridge.x, bridge.y, bridge.z, 0f, 0f);
        p.setHealth(p.getMaxHealth());
        p.getHungerManager().setFoodLevel(20);

        CrewMemberEntity c = spawnCrew(w, Role.CASEOH, bridge.add(2, 0, 1), 90f);
        m.caseoh = c.getUuid();
        m.speed = spawnCrew(w, Role.SPEED, vec(BATH[0], BATH[1], 6, 5), 0f).getUuid();
        m.forrest = spawnCrew(w, Role.FORREST, vec(BIOLAB[0], BIOLAB[1], 6, 6), 0f).getUuid();
        m.algo = spawnCrew(w, Role.ALGO, vec(ALGO_ROOM[0], ALGO_ROOM[1], 6, 6), 0f).getUuid();
        m.joe = spawnCrew(w, Role.JOE, vec(STORAGE[0], STORAGE[1], 6, 6), 0f).getUuid();
        GubbyEntity g = ModContent.GUBBY.create(w);
        Vec3d gp = vec(BIOLAB[0], BIOLAB[1], 8, 8);
        g.refreshPositionAndAngles(gp.x, gp.y, gp.z, 0f, 0f);
        w.spawnEntity(g);
        m.gubby = g.getUuid();

        m.bar = new ServerBossBar(Text.literal("Arrival at Jupiter"), BossBar.Color.BLUE, BossBar.Style.PROGRESS);
        m.bar.addPlayer(p);
        wearSuit(p);
        p.getInventory().offerOrDrop(new ItemStack(ModContent.SPACE_GUN));
        p.getInventory().offerOrDrop(new ItemStack(ModContent.SPACE_RATION, 3));

        title("JUPITER 2011", "15:00 until arrival", Formatting.GOLD, 10, 60, 20);
        m.schedule(40, () -> Dialogues.show(p, "caseoh.trip"));
    }

    // =====================================================================================
    // tick
    // =====================================================================================
    private static void tick() {
        Mission m = current;
        if (m == null || server == null) return;
        m.ticks++;
        ServerPlayerEntity p = player();
        ServerWorld w = space();
        if (p == null || w == null) {
            if (++m.offline > 20 * 90) { cleanupWorld(); closeMission(); }
            return;
        }
        m.offline = 0;
        if (m.pendingFail != null) { fail(p, m.pendingFail); return; }

        // scheduled actions
        List<Mission.Sched> due = new ArrayList<>();
        for (Mission.Sched s : m.sched) if (s.at <= m.ticks) due.add(s);
        m.sched.removeAll(due);
        for (Mission.Sched s : due) {
            if (current != m) return;
            s.run.run();
        }
        if (current != m) return;

        boolean here = inSpace(p);
        if (!here && m.phase != Phase.EARTH && m.ticks > 80) { fail(p, "You left the mission."); return; }

        if (m.frozen && m.frozenPos != null && p.getPos().squaredDistanceTo(m.frozenPos) > 0.04) {
            p.networkHandler.requestTeleport(m.frozenPos.x, m.frozenPos.y, m.frozenPos.z, m.frozenYaw, m.frozenPitch);
        }
        if (m.frozen && m.ticks % 20 == 0) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 4, true, false, false));
        }

        if (here) {
            if (m.ticks % 60 == 0) { // low gravity
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 100, 1, true, false, false));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0, true, false, false));
            }
            if (m.phase != Phase.EARTH) wearSuit(p);
            if (--m.rationCd <= 0) {
                m.rationCd = 2400;
                if (p.getInventory().count(ModContent.SPACE_RATION) < 2) p.getInventory().offerOrDrop(new ItemStack(ModContent.SPACE_RATION));
                if (!hasItem(p, ModContent.SPACE_GUN)) p.getInventory().offerOrDrop(new ItemStack(ModContent.SPACE_GUN));
            }
        }

        switch (m.phase) {
            case TRIP -> tickTrip(m, p);
            case FIND_FORREST -> tickFindForrest(m, p, w);
            case FIND_SPEED -> tickFindSpeed(m, p, w);
            case FIND_JOE -> tickFindJoe(m, p, w);
            case JOE_SCENE -> tickJoeScene(m, p, w);
            case MINIBOSS -> tickMiniboss(m, p, w);
            case MOON_WALK -> tickMoonWalk(m, p);
            case BOSS -> tickBoss(m, p, w);
            case FLEE -> tickFlee(m, p, w);
            default -> { }
        }
    }

    private static String arrow(ServerPlayerEntity p, Vec3d t) {
        double dx = t.x - p.getX(), dz = t.z - p.getZ();
        double rel = MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - p.getYaw());
        String[] a = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
        return a[Math.floorMod((int) Math.round(rel / 45.0), 8)];
    }

    private static void hud(ServerPlayerEntity p, String what, Vec3d target) {
        if (current.ticks % 10 != 0 || target == null) return;
        double d = Math.sqrt(Math.pow(target.x - p.getX(), 2) + Math.pow(target.z - p.getZ(), 2));
        p.sendMessage(Text.literal("Objective: " + what + "   " + arrow(p, target) + "   " + (int) d + "m").formatted(Formatting.GOLD), true);
    }

    private static String clock(int ticks) {
        int s = Math.max(0, ticks / 20);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    // ---------------------------------------------------------------- trip
    private static void tickTrip(Mission m, ServerPlayerEntity p) {
        m.tripLeft--;
        m.bar.setPercent(MathHelper.clamp(m.tripLeft / (float) Mission.TRIP_TICKS, 0f, 1f));
        if (m.ticks % 20 == 0) {
            m.bar.setName(Text.literal("Arrival in " + clock(m.tripLeft) + "   |   Toilet " + (m.toiletDone ? "✔" : "✘")
                    + "   Gubby " + (m.gubbyDone ? "✔" : "✘") + "   Key " + (m.keyDone ? "✔" : "✘")));
        }
        if (m.tripLeft == 12000) speak("Case O.", "10 minutes to go. Everything on track?");
        if (m.tripLeft == 6000) speak("Case O.", "5 minutes! If the tasks aren't done by landing, we're in serious trouble!");
        if (m.tripLeft == 1200) speak("Case O.", "ONE MINUTE!");

        if (m.tripLeft < 6000 && --m.hazardCd <= 0) {
            m.hazardCd = 300;
            if (!m.toiletDone) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 160, 0));
                p.sendMessage(Text.literal("The toilet is overflowing!").formatted(Formatting.DARK_GREEN), true);
            }
            if (!m.gubbyDone) {
                p.damage(p.getWorld().getDamageSources().generic(), 2.0f);
                p.sendMessage(Text.literal("A hungry Gubby is chewing on your leg!").formatted(Formatting.RED), true);
            }
        }
        if (m.tripLeft <= 0) {
            if (m.toiletDone && m.gubbyDone && m.keyDone) land();
            else {
                List<String> bad = new ArrayList<>();
                if (!m.toiletDone) bad.add("the toilet flooded the engine room");
                if (!m.gubbyDone) bad.add("Gubby went berserk");
                if (!m.keyDone) bad.add("O Algo's vault alarm shut down the ship");
                m.pendingFail = "The ship crashed: " + String.join(", ", bad) + ".";
            }
        }
    }

    private static void checkAllDone() {
        Mission m = current;
        if (m.toiletDone && m.gubbyDone && m.keyDone) {
            speak("Case O.", "All three jobs done! Great work, rookie. We can land early if you want. Just ask me.");
        }
    }

    public static void skipTrip(ServerPlayerEntity p) {
        Mission m = activeFor(p);
        if (m == null || m.phase != Phase.TRIP || !(m.toiletDone && m.gubbyDone && m.keyDone)) return;
        m.tripLeft = Math.min(m.tripLeft, 200);
        speak("Case O.", "Engaging the boosters. Landing in 10 seconds!");
    }

    public static void guide(ServerPlayerEntity p, Role role) {
        Mission m = activeFor(p);
        if (m == null) return;
        CrewMemberEntity c = crew(m.caseoh);
        UUID id = switch (role) { case SPEED -> m.speed; case FORREST -> m.forrest; case ALGO -> m.algo; case JOE -> m.joe; default -> null; };
        if (role == Role.JOE) {
            Dialogues.say(p, "Case O.", "Joe? No idea. Haven't seen him for hours. You'll have to find him yourself somewhere on this ship.");
            return;
        }
        Entity target = ent(id);
        if (c == null || target == null) return;
        c.guideTo(target.getPos(), 800);
        if (target instanceof net.minecraft.entity.LivingEntity le) le.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 400, 0, false, false, false));
        Dialogues.say(p, "Case O.", "Follow me! (" + role.displayName + " is glowing so you can spot them.)");
    }

    public static void guideRoom(ServerPlayerEntity p, String room) {
        Mission m = activeFor(p);
        if (m == null) return;
        CrewMemberEntity c = crew(m.caseoh);
        if (c == null) return;
        int[] cell = switch (room) { case "TOOLS" -> TOOLS; case "GALLEY" -> GALLEY; case "LOUNGE" -> LOUNGE; default -> CARGO; };
        c.guideTo(center(cell), 800);
        Dialogues.say(p, "Case O.", "This way!");
    }

    public static void giveKey(ServerPlayerEntity p) {
        Mission m = activeFor(p);
        if (m == null || m.keyDone || !hasItem(p, ModContent.SAFE_KEY)) return;
        removeOne(p, ModContent.SAFE_KEY);
        m.keyDone = true;
        Dialogues.say(p, "O Algo", "YES! That's the one! Thank you, thank you, THANK YOU! Hahaha!");
        checkAllDone();
    }

    // ---------------------------------------------------------------- task objects
    public static void onTaskBlock(ServerPlayerEntity p, TaskBlock.Kind kind, BlockPos pos) {
        Mission m = activeFor(p);
        if (m == null) {
            p.sendMessage(Text.literal("It doesn't seem to do anything.").formatted(Formatting.GRAY), true);
            return;
        }
        switch (kind) {
            case TOILET -> useToilet(m, p);
            case TOOL_CRATE -> {
                if (!m.hasTools) {
                    m.hasTools = true;
                    p.getInventory().offerOrDrop(new ItemStack(ModContent.WRENCH));
                    p.getInventory().offerOrDrop(new ItemStack(ModContent.PLUNGER));
                    p.sendMessage(Text.literal("You found a Wrench and a Plunger!").formatted(Formatting.GREEN), true);
                } else p.sendMessage(Text.literal("The crate is empty.").formatted(Formatting.GRAY), true);
            }
            case SNACK_CRATE -> giveOnce(p, ModContent.GUBBY_SNACK, m.fedSnack, "a Gubby Snack");
            case DRINK -> giveOnce(p, ModContent.GUBBY_DRINK, m.fedDrink, "a Gubby Drink");
            case LOCKER -> useLocker(m, p, pos);
            case HATCH -> { if (m.phase == Phase.FLEE) escapeToEarth(); else p.sendMessage(Text.literal("The capsule is locked. Not yet.").formatted(Formatting.GRAY), true); }
        }
    }

    private static void giveOnce(ServerPlayerEntity p, Item item, boolean alreadyFed, String name) {
        if (alreadyFed) { p.sendMessage(Text.literal("Gubby already got that.").formatted(Formatting.GRAY), true); return; }
        if (hasItem(p, item)) { p.sendMessage(Text.literal("You already carry one.").formatted(Formatting.GRAY), true); return; }
        p.getInventory().offerOrDrop(new ItemStack(item));
        p.sendMessage(Text.literal("You grabbed " + name + ". Take it to Gubby!").formatted(Formatting.GREEN), true);
    }

    private static void useToilet(Mission m, ServerPlayerEntity p) {
        ServerWorld w = (ServerWorld) p.getWorld();
        if (m.toiletDone) { p.sendMessage(Text.literal("The toilet works perfectly.").formatted(Formatting.GRAY), true); return; }
        if (!m.hasTools) { p.sendMessage(Text.literal("It's clogged. You need a Plunger and a Wrench (Tool Room).").formatted(Formatting.RED), true); return; }
        Item held = p.getMainHandStack().getItem();
        if (!m.plungedAll) {
            if (held != ModContent.PLUNGER) { p.sendMessage(Text.literal("Hold the Plunger and right-click!").formatted(Formatting.YELLOW), true); return; }
            m.plunges++;
            sound(w, p.getPos(), SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 1f, 1f);
            w.spawnParticles(ParticleTypes.BUBBLE_POP, TOILET.getX() + 0.5, TOILET.getY() + 1.1, TOILET.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.05);
            p.sendMessage(Text.literal("Plunging... " + m.plunges + "/5").formatted(Formatting.AQUA), true);
            if (m.plunges >= 5) {
                m.plungedAll = true;
                speak("Darren Watkins Jr.", "That loosened it! Now tighten the bolts with the Wrench!");
            }
        } else {
            if (held != ModContent.WRENCH) { p.sendMessage(Text.literal("Hold the Wrench and right-click!").formatted(Formatting.YELLOW), true); return; }
            m.toiletDone = true;
            sound(w, p.getPos(), SoundEvents.BLOCK_ANVIL_USE, 0.6f, 1.4f);
            speak("Darren Watkins Jr.", "FIXED! You're a legend!");
            checkAllDone();
        }
    }

    private static final String[] JUNK = {"an old sock", "a single space glove", "a rubber duck", "a moldy sandwich", "space cheese",
            "a rusty key ... the teeth are all wrong. That's NOT the right key!", "a banana", "a tiny plastic astronaut",
            "a fake key made of chocolate. That's NOT the right key!", "a stack of unpaid space taxes"};

    private static void useLocker(Mission m, ServerPlayerEntity p, BlockPos pos) {
        int idx = -1;
        for (int i = 0; i < 8; i++) if (locker(i).equals(pos)) idx = i;
        if (idx < 0) return;
        if (!m.opened.add(idx)) { p.sendMessage(Text.literal("You already searched this locker.").formatted(Formatting.GRAY), true); return; }
        if (idx == m.realLocker) {
            p.getInventory().offerOrDrop(new ItemStack(ModContent.SAFE_KEY));
            p.sendMessage(Text.literal("You found a shiny Safe Key! Bring it to O Algo!").formatted(Formatting.GOLD), false);
        } else {
            String junk = JUNK[p.getWorld().random.nextInt(JUNK.length)];
            p.sendMessage(Text.literal("Inside the locker you find " + junk).formatted(junk.contains("NOT") ? Formatting.RED : Formatting.GRAY), false);
        }
    }

    public static void onGubbyUse(ServerPlayerEntity p, GubbyEntity g) {
        Mission m = activeFor(p);
        if (m == null) { p.sendMessage(Text.literal("Gubby blinks at you.").formatted(Formatting.GRAY), true); return; }
        ItemStack held = p.getMainHandStack();
        ServerWorld w = (ServerWorld) p.getWorld();
        if (held.isOf(ModContent.GUBBY_SNACK) && !m.fedSnack) { held.decrement(1); m.fedSnack = true; }
        else if (held.isOf(ModContent.GUBBY_DRINK) && !m.fedDrink) { held.decrement(1); m.fedDrink = true; }
        else { p.sendMessage(Text.literal("Gubby wants a Snack AND a Drink. (Snack " + (m.fedSnack ? "✔" : "✘") + ", Drink " + (m.fedDrink ? "✔" : "✘") + ")").formatted(Formatting.YELLOW), true); return; }
        w.spawnParticles(ParticleTypes.HEART, g.getX(), g.getY() + 0.8, g.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
        sound(w, g.getPos(), SoundEvents.ENTITY_GENERIC_EAT, 1f, 1.2f);
        if (m.fedSnack && m.fedDrink && !m.gubbyDone) {
            m.gubbyDone = true;
            speak("Forrest Waldron", "Gubby is full and happy! You saved the day!");
            checkAllDone();
        }
    }

    // =====================================================================================
    // landing, moon, horror
    // =====================================================================================
    private static void land() {
        Mission m = current;
        ServerPlayerEntity p = player();
        ServerWorld w = space();
        m.phase = Phase.MOON_VIEW;
        m.bar.clearPlayers();
        discard(m.algo); discard(m.gubby);
        blackout(p, 50);
        title("LANDING", "A moon of Jupiter", Formatting.GOLD, 5, 40, 10);
        m.schedule(25, () -> {
            p.teleport(w, MOON_SPAWN.x, MOON_SPAWN.y, MOON_SPAWN.z, 180f, -12f);
            freeze(p, null);
            m.frozenYaw = 180f; m.frozenPitch = -14f;
            moveEntity(ent(m.caseoh), MOON_SPAWN.add(2, 0, 0));
            CrewMemberEntity c = crew(m.caseoh);
            if (c != null) { c.followsPlayer = false; c.guideTicks = 0; }
        });
        m.schedule(100, () -> speak("Case O.", "We made it... Rookie, look at that. JUPITER."));
        m.schedule(190, () -> title("JUPITER", "It is enormous.", Formatting.GOLD, 10, 60, 20));
        m.schedule(300, () -> speak("Case O.", "Forrest would've loved this view."));
        m.schedule(400, () -> {
            sound(w, p.getPos(), ModContent.INCIDENT_A, 1.5f, 1f);
            speak("O Algo", "AAAAH! HELP! HELP ME! THE KEYS ARE CHASING ME!");
            title("AAAAH!", "It came from the ship.", Formatting.RED, 0, 40, 10);
        });
        m.schedule(470, () -> speak("Keys", "Keys keys keys... O algo... O algo..."));
        m.schedule(520, () -> speak("Case O.", "THE SHIP! Get back inside, NOW!"));
        m.schedule(560, () -> { blackout(p, 50); });
        m.schedule(580, MissionManager::enterDarkShip);
    }

    private static void enterDarkShip() {
        Mission m = current;
        ServerPlayerEntity p = player();
        ServerWorld w = space();
        ShipBuilder.setLit(w, false);
        Vec3d air = center(AIRLOCK);
        p.teleport(w, air.x, air.y, air.z, 0f, 0f);
        unfreeze();
        sound(w, air, SoundEvents.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
        CrewMemberEntity c = crew(m.caseoh);
        moveEntity(c, air.add(1.5, 0, 0));
        if (c != null) { c.setArmed(true); c.followsPlayer = true; }
        moveEntity(ent(m.forrest), center(GREENHOUSE));
        moveEntity(ent(m.speed), center(WORKSHOP));
        CrewMemberEntity j = crew(m.joe);
        moveEntity(j, HALL_CENTER);
        if (j != null) j.setAiDisabled(true);
        for (int i = 0; i < 10; i++) { // the keys surrounding Joe stay still for now
            double a = i * Math.PI / 5;
            KeyEntity k = spawnKey(w, Tier.YELLOW, HALL_CENTER.add(Math.cos(a) * 4, 0, Math.sin(a) * 4));
            if (k != null) { k.setAiDisabled(true); m.ringKeys.add(k.getUuid()); }
        }
        m.phase = Phase.FIND_FORREST;
        m.spawnCd = 200;
        m.bar = new ServerBossBar(Text.literal("Survive."), BossBar.Color.RED, BossBar.Style.PROGRESS);
        m.bar.setPercent(1f);
        m.bar.addPlayer(p);
        m.bar.setName(Text.literal("Find the crew"));
        title("THE LIGHTS ARE OUT", "Find the others.", Formatting.DARK_RED, 10, 60, 20);
        speak("Case O.", "The power is dead... Stay close. Shoot anything that moves. Right-click with the Space Gun.");
    }

    private static void waveSpawner(Mission m, ServerPlayerEntity p, ServerWorld w) {
        if (--m.spawnCd > 0) return;
        m.spawnCd = 220;
        int alive = w.getEntitiesByClass(KeyEntity.class, p.getBoundingBox().expand(40), k -> k.isAlive() && !k.isAiDisabled()).size();
        if (alive < 4) spawnKey(w, Tier.YELLOW, spotNear(w, p.getPos(), 9, 14));
    }

    private static boolean near(ServerPlayerEntity p, Entity e, double r) {
        return e != null && Math.abs(p.getY() - e.getY()) < 4 && Math.sqrt(Math.pow(p.getX() - e.getX(), 2) + Math.pow(p.getZ() - e.getZ(), 2)) < r;
    }

    private static void tickFindForrest(Mission m, ServerPlayerEntity p, ServerWorld w) {
        waveSpawner(m, p, w);
        Entity f = ent(m.forrest);
        hud(p, "Find Forrest Waldron", f == null ? null : f.getPos());
        if (near(p, f, 6)) forrestScene((CrewMemberEntity) f, p, w);
    }

    private static void forrestScene(CrewMemberEntity f, ServerPlayerEntity p, ServerWorld w) {
        Mission m = current;
        m.phase = Phase.FORREST_SCENE;
        freeze(p, f.getEyePos());
        CrewMemberEntity c = crew(m.caseoh);
        if (c != null) c.followsPlayer = false;
        speak("Forrest Waldron", "Case! You're alive! Please, the Keys, they're everywhere, they...");
        m.schedule(60, () -> {
            for (int i = 0; i < 4; i++) {
                Vec3d away = f.getPos().subtract(p.getPos()).normalize().multiply(5);
                KeyEntity k = spawnKey(w, Tier.YELLOW, f.getPos().add(away).add((i - 1.5) * 1.2, 0, (i % 2) * 1.2));
                if (k != null) k.setTarget(f);
            }
            sound(w, f.getPos(), SoundEvents.ENTITY_VEX_CHARGE, 1.5f, 0.6f);
            speak("Keys", "Keys keys keys!");
        });
        m.schedule(130, () -> {
            w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, f.getX(), f.getY() + 1, f.getZ(), 20, 0.4, 0.5, 0.4, 0.1);
            sound(w, f.getPos(), SoundEvents.ENTITY_PLAYER_HURT, 1.5f, 0.7f);
            f.discard();
            title("Forrest Waldron did perish", "on that mission to Jupiter.", Formatting.RED, 5, 70, 20);
            if (c != null) c.cryTicks = 220;
            speak("Case O.", "...No. No, no, no...");
            narrate("Case O. weeps");
        });
        m.schedule(240, () -> {
            unfreeze();
            if (c != null) c.followsPlayer = true;
            m.phase = Phase.FIND_SPEED;
            m.bar.setName(Text.literal("Find Darren"));
            speak("Case O.", "We keep going... for them. Darren might still be out there.");
        });
    }

    private static void tickFindSpeed(Mission m, ServerPlayerEntity p, ServerWorld w) {
        waveSpawner(m, p, w);
        Entity s = ent(m.speed);
        hud(p, "Find Darren Watkins Jr.", s == null ? null : s.getPos());
        if (near(p, s, 6)) {
            CrewMemberEntity sp = (CrewMemberEntity) s;
            sp.followsPlayer = true;
            sp.setMortal(true);
            m.phase = Phase.FIND_JOE;
            m.bar.setName(Text.literal("Find the great hall"));
            speak("Darren Watkins Jr.", "Case?! You're alive?! Don't leave me! I'm unarmed!");
            speak("Case O.", "Stay close, Darren. If the Keys get you, we're done for.");
        }
    }

    private static void tickFindJoe(Mission m, ServerPlayerEntity p, ServerWorld w) {
        waveSpawner(m, p, w);
        hud(p, "Search the great hall", HALL_CENTER);
        if (Math.sqrt(Math.pow(p.getX() - HALL_CENTER.x, 2) + Math.pow(p.getZ() - HALL_CENTER.z, 2)) < 15 && Math.abs(p.getY() - HALL_CENTER.y) < 4) joeScene(p, w);
    }

    private static void joeScene(ServerPlayerEntity p, ServerWorld w) {
        Mission m = current;
        m.phase = Phase.JOE_SCENE;
        freeze(p, HALL_CENTER.add(0, 1.6, 0));
        CrewMemberEntity c = crew(m.caseoh), s = crew(m.speed), j = crew(m.joe);
        if (c != null) { c.followsPlayer = false; c.getNavigation().stop(); }
        if (s != null) { s.followsPlayer = false; s.getNavigation().stop(); }
        speak("Joe Bartolozzi", "Well, well. You actually made it this far.");
        m.schedule(90, () -> speak("Case O.", "Joe?! What is going on?!"));
        m.schedule(150, () -> speak("Joe Bartolozzi", "Did you really think the ship just... broke down?"));
        m.schedule(230, () -> speak("Joe Bartolozzi", "I opened the airlock myself. The Keys only needed someone to let them in."));
        m.schedule(320, () -> speak("Joe Bartolozzi", "You were all so naive. They promised me everything..."));
        m.schedule(400, () -> speak("Darren Watkins Jr.", "Case... get out of here. Take care of the rookie."));
        m.schedule(430, () -> {
            if (s != null && j != null) s.getNavigation().startMovingTo(j, 1.3);
            narrate("Darren charges at Joe");
        });
        m.schedule(520, () -> {
            if (s != null && j != null) s.refreshPositionAndAngles(j.getX() + 1.2, j.getY(), j.getZ(), 90f, 0f);
        });
        for (int t = 525; t < 600; t += 5) {
            m.schedule(t, () -> {
                if (j != null) w.spawnParticles(ParticleTypes.CRIT, j.getX() + 0.6, j.getY() + 1, j.getZ(), 10, 0.5, 0.5, 0.5, 0.2);
                sound(w, HALL_CENTER, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1f, 1f);
            });
        }
        m.schedule(610, () -> {
            w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, HALL_CENTER.x, HALL_CENTER.y, HALL_CENTER.z, 2, 0.5, 0.5, 0.5, 0);
            sound(w, HALL_CENTER, SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, 2f, 0.6f);
            sound(w, HALL_CENTER, SoundEvents.ENTITY_WARDEN_ROAR, 2f, 0.8f);
            KeyEntity g = spawnKey(w, Tier.GIANT_RED, HALL_CENTER);
            if (g != null) { g.setInvulnerable(true); m.giant = g.getUuid(); }
            narrate("A GIANT red Key bursts out of the floor");
        });
        m.schedule(650, () -> {
            discard(m.joe); discard(m.speed);
            w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, HALL_CENTER.x, HALL_CENTER.y + 1, HALL_CENTER.z, 30, 0.8, 0.6, 0.8, 0.1);
            title("Darren Watkins Jr. sacrificed himself", "Joe Bartolozzi is gone too.", Formatting.RED, 5, 70, 20);
            if (c != null) c.cryTicks = 120;
            speak("Case O.", "DARREEEEN!!!");
        });
        m.schedule(740, () -> {
            for (UUID id : m.ringKeys) discard(id);
            m.ringKeys.clear();
            speak("Case O.", "Kill them ALL! There's no other way out!");
            beginMiniboss(p, w);
        });
    }

    private static void tickJoeScene(Mission m, ServerPlayerEntity p, ServerWorld w) { /* scripted */ }

    private static void beginMiniboss(ServerPlayerEntity p, ServerWorld w) {
        Mission m = current;
        unfreeze();
        CrewMemberEntity c = crew(m.caseoh);
        if (c != null) c.followsPlayer = true;
        m.phase = Phase.MINIBOSS;
        int[][] plan = {{15, Tier.YELLOW.ordinal()}, {5, Tier.BLUE.ordinal()}, {3, Tier.RED.ordinal()}};
        for (int[] pl : plan) {
            int made = 0, tries = 0;
            while (made < pl[0] && tries++ < 200) {
                KeyEntity k = spawnKey(w, Tier.byId(pl[1]), spotNear(w, HALL_CENTER, 6, 11));
                if (k != null) { m.fightKeys.add(k.getUuid()); made++; }
            }
        }
        m.fightTotal = m.fightKeys.size();
        m.bar.setColor(BossBar.Color.RED);
        m.bar.setName(Text.literal("Keys remaining: " + m.fightTotal));
        m.bar.setPercent(1f);
        title("KILL THEM ALL", "15 yellow, 5 blue, 3 red... and the giant one", Formatting.DARK_RED, 5, 70, 20);
    }

    private static void tickMiniboss(Mission m, ServerPlayerEntity p, ServerWorld w) {
        Iterator<UUID> it = m.fightKeys.iterator();
        while (it.hasNext()) {
            Entity e = ent(it.next());
            if (e == null || !e.isAlive()) it.remove();
        }
        Entity g = ent(m.giant);
        if (!m.fightKeys.isEmpty()) {
            m.bar.setName(Text.literal("Keys remaining: " + m.fightKeys.size()));
            m.bar.setPercent(m.fightKeys.size() / (float) Math.max(1, m.fightTotal));
            return;
        }
        if (g instanceof KeyEntity gk && gk.isAlive()) {
            if (gk.isInvulnerable()) {
                gk.setInvulnerable(false);
                speak("Case O.", "Its shield is gone! Take down the giant one!");
                sound(w, gk.getPos(), SoundEvents.BLOCK_GLASS_BREAK, 2f, 0.5f);
            }
            m.bar.setName(Text.literal("Giant Key"));
            m.bar.setPercent(MathHelper.clamp(gk.getHealth() / gk.getMaxHealth(), 0f, 1f));
        } else {
            escapeScene(p, w);
        }
    }

    private static void escapeScene(ServerPlayerEntity p, ServerWorld w) {
        Mission m = current;
        m.phase = Phase.ESCAPE_SCENE;
        m.bar.clearPlayers();
        freeze(p, HALL_CENTER);
        w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, HALL_CENTER.x, HALL_CENTER.y + 1, HALL_CENTER.z, 3, 1, 1, 1, 0);
        sound(w, HALL_CENTER, SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, 2f, 0.5f);
        speak("Case O.", "It's falling! The hull... it's breaking apart!");
        for (int z = 58; z <= 62; z++) for (int y = FLOOR + 1; y <= FLOOR + 4; y++) {
            w.setBlockState(new BlockPos(96, y, z), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        m.schedule(50, () -> speak("Case O.", "A hole in the hull! JUMP!"));
        m.schedule(110, () -> blackout(p, 50));
        m.schedule(130, () -> {
            p.teleport(w, MOON_SPAWN.x, MOON_SPAWN.y, MOON_SPAWN.z, 180f, 0f);
            freeze(p, null);
            moveEntity(ent(m.caseoh), MOON_SPAWN.add(2, 0, 0));
        });
        m.schedule(190, () -> speak("Case O.", "We're out... Where is O Algo?"));
        m.schedule(240, () -> {
            m.phase = Phase.MOON_WALK;
            m.walkStart = m.ticks;
            m.walkLen = 380;
            m.walkFrom = MOON_SPAWN;
            m.walkTo = ALGO_BODY.add(5, 0, 5);
            narrate("You walk across the moon");
        });
    }

    private static void tickMoonWalk(Mission m, ServerPlayerEntity p) {
        double t = MathHelper.clamp((m.ticks - m.walkStart) / (double) m.walkLen, 0, 1);
        Vec3d pos = m.walkFrom.lerp(m.walkTo, t);
        m.frozenPos = pos;
        double dx = ALGO_BODY.x - pos.x, dz = ALGO_BODY.z - pos.z;
        m.frozenYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        m.frozenPitch = (float) (t < 0.5 ? -8 : 5);
        p.networkHandler.requestTeleport(pos.x, pos.y, pos.z, m.frozenYaw, m.frozenPitch);
        CrewMemberEntity c = crew(m.caseoh);
        if (c != null) c.getNavigation().startMovingTo(pos.x + 2, pos.y, pos.z + 1, 1.3);
        int e = m.ticks - m.walkStart;
        if (e == 80) title("Jupiter looms in the distance", "", Formatting.GOLD, 10, 60, 20);
        if (e == 190) narrate("Far away, a tiny blue dot: the Earth");
        if (t >= 1.0) algoScene(p);
    }

    private static void algoScene(ServerPlayerEntity p) {
        Mission m = current;
        ServerWorld w = space();
        m.phase = Phase.ALGO_SCENE;
        CrewMemberEntity a = spawnCrew(w, Role.ALGO, ALGO_BODY, 0f);
        a.setDeadPose(true);
        m.algo = a.getUuid();
        freeze(p, ALGO_BODY);
        title("O Algo", "...", Formatting.YELLOW, 10, 80, 20);
        speak("Case O.", "No... no no no... O Algo...");
        CrewMemberEntity c = crew(m.caseoh);
        if (c != null) c.cryTicks = 200;
        m.schedule(120, () -> {
            Vec3d at = ALGO_BODY.add(-12, 0, -12);
            KeyEntity boss = spawnKey(w, Tier.BOSS, at);
            if (boss != null) { m.boss = boss.getUuid(); lookFrozen(p, boss.getEyePos()); }
            sound(w, ALGO_BODY, SoundEvents.ENTITY_WARDEN_EMERGE, 2f, 0.6f);
            speak("The Key", "Keys... Keys... Keys...");
        });
        m.schedule(200, () -> {
            unfreeze();
            if (c != null) { c.followsPlayer = true; c.guideTicks = 0; }
            m.phase = Phase.BOSS;
            m.bar = new ServerBossBar(Text.literal("The Key"), BossBar.Color.PURPLE, BossBar.Style.PROGRESS);
            m.bar.addPlayer(p);
            speak("Case O.", "Fight it! Aim for the face!");
        });
    }

    private static void tickBoss(Mission m, ServerPlayerEntity p, ServerWorld w) {
        Entity e = ent(m.boss);
        if (!(e instanceof KeyEntity boss) || !boss.isAlive()) { fleeNow(p); return; }
        m.bar.setPercent(MathHelper.clamp(boss.getHealth() / boss.getMaxHealth(), 0f, 1f));
        if (m.ticks % 220 == 0) {
            int ys = w.getEntitiesByClass(KeyEntity.class, boss.getBoundingBox().expand(30), k -> k.getTier() == Tier.YELLOW && k.isAlive()).size();
            if (ys < 4) { spawnKey(w, Tier.YELLOW, spotNear(w, boss.getPos(), 4, 8)); spawnKey(w, Tier.YELLOW, spotNear(w, boss.getPos(), 4, 8)); }
        }
        if (boss.getHealth() <= boss.getMaxHealth() * 0.5f) fleeNow(p);
    }

    private static void fleeNow(ServerPlayerEntity p) {
        Mission m = current;
        if (m.phase == Phase.FLEE) return;
        m.phase = Phase.FLEE;
        Entity e = ent(m.boss);
        if (e instanceof KeyEntity boss) {
            boss.setInvulnerable(true);
            boss.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.37);
        }
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1200, 1, false, false, false));
        m.bar.setName(Text.literal("RUN to the escape capsule!"));
        m.bar.setColor(BossBar.Color.RED);
        title("RUN!", "It's too strong! To the escape capsule!", Formatting.DARK_RED, 5, 60, 10);
        speak("Case O.", "THIS IS NOT WORKING! RUN TO THE ESCAPE CAPSULE! GO GO GO!");
    }

    private static void tickFlee(Mission m, ServerPlayerEntity p, ServerWorld w) {
        Vec3d cap = Vec3d.ofCenter(CAPSULE);
        hud(p, "Escape capsule", cap);
        double d = p.getPos().distanceTo(cap);
        m.bar.setPercent(MathHelper.clamp(1f - (float) (d / 60.0), 0f, 1f));
        if (d < 3.5) escapeToEarth();
    }

    // =====================================================================================
    // ending
    // =====================================================================================
    private static void escapeToEarth() {
        Mission m = current;
        if (m.phase == Phase.EARTH) return;
        ServerPlayerEntity p = player();
        m.phase = Phase.EARTH;
        m.bar.clearPlayers();
        freeze(p, null);
        blackout(p, 100);
        title("Escape capsule launched", "", Formatting.GOLD, 5, 40, 10);
        m.schedule(60, () -> {
            ServerWorld rw = server.getWorld(m.returnDim);
            cleanupWorld();
            p.removeStatusEffect(StatusEffects.SPEED);
            p.teleport(rw, m.returnPos.x, m.returnPos.y, m.returnPos.z, m.returnYaw, 0f);
            freeze(p, null);
            Vec3d base = m.returnPos;
            CrewMemberEntity cry = ModContent.CREW.create(rw);
            cry.setRole(Role.CASEOH);
            cry.refreshPositionAndAngles(base.x + 1.5, base.y, base.z + 0.5, 90f, 0f);
            cry.cryTicks = 600;
            cry.setAiDisabled(true);
            rw.spawnEntity(cry);
            m.temp.add(cry.getUuid());
            String[] names = {"Reporter", "Crowd", "Crowd", "Doctor", "Crowd", "Reporter", "Crowd", "NASA Official"};
            for (int i = 0; i < names.length; i++) {
                double a = i * Math.PI * 2 / names.length;
                VillagerEntity v = EntityType.VILLAGER.create(rw);
                v.setCustomName(Text.literal(names[i]));
                v.setAiDisabled(true);
                v.setInvulnerable(true);
                v.refreshPositionAndAngles(base.x + Math.cos(a) * 4.0, base.y, base.z + Math.sin(a) * 4.0, (float) Math.toDegrees(a) + 90f, 0f);
                rw.spawnEntity(v);
                m.temp.add(v.getUuid());
            }
            speak("Reporter", "You're back! What happened up there?!");
        });
        m.schedule(160, () -> speak("NASA Official", "Where are the others? Where is the rest of the crew?!"));
        m.schedule(240, () -> speak("Reporter", "Please, say something!"));
        m.schedule(320, () -> narrate("You don't answer. You and Case O. just cry"));
        m.schedule(420, () -> speak("Crowd", "...Did they not make it?"));
        m.schedule(520, () -> title("THE END", "Jupiter 2011", Formatting.DARK_RED, 20, 120, 40));
        m.schedule(720, MissionManager::finishSuccess);
    }

    private static void finishSuccess() {
        ServerPlayerEntity p = player();
        Mission m = current;
        ServerWorld rw = server.getWorld(m.returnDim);
        for (UUID id : m.temp) { Entity e = rw.getEntity(id); if (e != null) e.discard(); }
        if (p != null) {
            stripGear(p);
            p.clearStatusEffects();
            p.sendMessage(Text.literal("Mission complete. You survived Jupiter 2011.").formatted(Formatting.GOLD), false);
        }
        closeMission();
    }

    public static void fail(ServerPlayerEntity p, String reason) {
        Mission m = current;
        if (m == null) return;
        ServerWorld rw = server.getWorld(m.returnDim);
        if (m.bar != null) m.bar.clearPlayers();
        if (rw != null) for (UUID id : m.temp) { Entity e = rw.getEntity(id); if (e != null) e.discard(); }
        cleanupWorld();
        stripGear(p);
        p.clearStatusEffects();
        p.setHealth(p.getMaxHealth());
        if (rw != null) p.teleport(rw, m.returnPos.x, m.returnPos.y, m.returnPos.z, m.returnYaw, 0f);
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 80, 20));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.literal(reason).formatted(Formatting.GRAY)));
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("MISSION FAILED").formatted(Formatting.DARK_RED)));
        closeMission();
    }

    private static void closeMission() {
        if (current != null && current.bar != null) current.bar.clearPlayers();
        current = null;
    }

    /** Removes every mod entity from the space dimension and turns the lights back on. */
    public static void cleanupWorld() {
        ServerWorld w = space();
        if (w == null) return;
        List<Entity> kill = new ArrayList<>();
        for (Entity e : w.iterateEntities()) {
            if (e instanceof CrewMemberEntity || e instanceof KeyEntity || e instanceof GubbyEntity) kill.add(e);
        }
        for (Entity e : kill) e.discard();
        if (ShipBuilder.isBuilt(w)) ShipBuilder.setLit(w, true);
    }

    // =====================================================================================
    // hints, admin
    // =====================================================================================
    public static void hint(ServerPlayerEntity p) {
        Mission m = activeFor(p);
        if (m == null) return;
        String s = switch (m.phase) {
            case FIND_FORREST -> "Forrest's last known position is in the Greenhouse, west of the Bridge.";
            case FIND_SPEED -> "Darren was working in the Workshop, in the south-west corner of the ship.";
            case FIND_JOE -> "The great hall is the huge room in the south-east corner. I can hear the Keys there.";
            case MINIBOSS -> "Kill every Key in here!";
            case FLEE -> "THE CAPSULE! Next to our rocket!";
            default -> "Just keep moving!";
        };
        Dialogues.say(p, "Case O.", s + " (Watch the objective arrow on your action bar.)");
    }

    public static void adminLand(ServerPlayerEntity p) {
        Mission m = current;
        if (m == null) { p.sendMessage(Text.literal("No mission running."), false); return; }
        if (m.phase == Phase.TRIP) { m.toiletDone = m.gubbyDone = m.keyDone = true; m.tripLeft = 40; }
    }

    public static void adminAbort(ServerPlayerEntity p) {
        if (current != null) fail(p, "Aborted by an admin.");
    }
}
