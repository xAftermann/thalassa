// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver;

import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Asks for a square of chunks at once and measures until the last one is there. Looks every few milliseconds from a thread of its own. */
final class Batch {
    final int n;
    volatile double took = -1;
    /** What all threads of the game together worked in that time. */
    volatile double worked;
    private final ServerLevel level;
    private final int x;
    private final int z;
    private boolean asked;
    private volatile long began;
    private long workedBefore;

    Batch(ServerLevel level, int x, int z, int n) {
        this.level = level;
        this.x = x;
        this.z = z;
        this.n = n;
    }

    private static long work() {
        return ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class).getProcessCpuTime();
    }

    boolean done(Minecraft mc) {
        if (!asked) {
            asked = true;
            mc.getSingleplayerServer().execute(() -> {
                workedBefore = work();
                began = System.nanoTime();
                ServerChunkCache source = level.getChunkSource();
                for (int i = 0; i < n * n; i++) {
                    ChunkPos pos = new ChunkPos(x + i % n, z + i / n);
                    Game.hold(source, pos);
                }
                look();
            });
        }
        return took >= 0;
    }

    /** Runs on the server between its ticks until everything is there. */
    private void look() {
        ServerChunkCache source = level.getChunkSource();
        for (int i = 0; i < n * n; i++) {
            if (source.getChunkNow(x + i % n, z + i / n) == null) {
                Thread waiter = new Thread(() -> {
                    try {
                        Thread.sleep(5);
                    } catch (InterruptedException e) {
                        return;
                    }
                    level.getServer().execute(this::look);
                }, "driver wait");
                waiter.setDaemon(true);
                waiter.start();
                return;
            }
        }
        worked = (work() - workedBefore) / 1e6;
        took = (System.nanoTime() - began) / 1e6;
        for (int i = 0; i < n * n; i++) {
            ChunkPos pos = new ChunkPos(x + i % n, z + i / n);
            Game.drop(source, pos);
        }
    }
}
