package com.jupiter2011.game;

import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** State of the one active mission. */
public class Mission {
    public static final int TRIP_TICKS = 15 * 60 * 20;

    public static final class Sched {
        public final int at;
        public final Runnable run;
        Sched(int at, Runnable run) { this.at = at; this.run = run; }
    }

    public final UUID playerId;
    public MissionManager.Phase phase = MissionManager.Phase.TRIP;
    public int ticks, offline, tripLeft = TRIP_TICKS, spawnCd = 100, rationCd = 0, hazardCd = 0;

    // tasks
    public boolean hasTools, toiletDone, plungedAll, fedSnack, fedDrink, gubbyDone, keyDone;
    public int plunges, realLocker;
    public final Set<Integer> opened = new HashSet<>();

    // cutscene control
    public boolean frozen;
    public Vec3d frozenPos;
    public float frozenYaw, frozenPitch;
    public String pendingFail;
    public final List<Sched> sched = new ArrayList<>();

    // entities
    public UUID caseoh, forrest, speed, algo, joe, gubby, giant, boss;
    public final Set<UUID> fightKeys = new HashSet<>();
    public final Set<UUID> ringKeys = new HashSet<>();
    public final List<UUID> temp = new ArrayList<>();
    public int fightTotal;

    // misc
    public RegistryKey<World> returnDim;
    public Vec3d returnPos;
    public float returnYaw;
    public ServerBossBar bar;
    public int walkStart, walkLen;
    public Vec3d walkFrom, walkTo;

    public Mission(UUID playerId) { this.playerId = playerId; }

    public void schedule(int delay, Runnable r) { sched.add(new Sched(ticks + delay, r)); }
}
