/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Decides where a step of a chunk runs. The game itself does most of them one after the other.
 * In: a step the game wants to take now. Out: the same step, on a thread of the common pool.
 *
 * Plans of buildings, surface and caves change only their own chunk, so they need no order. Decoration also changes the eight chunks around and the
 * buildings that pass through, so it goes through the lanes and keeps the order of the game wherever two chunks meet.
 * INVARIANT: the whole step runs inside its lane, also the change of the status, because the next decoration looks at it.
 */
package woldan.thalassa.steps;

import com.mojang.math.OctahedralGroup;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.20.5
import net.minecraft.world.level.chunk.status.ChunkStatus;
//? else
//~ import net.minecraft.world.level.chunk.ChunkStatus;
//? end
import net.minecraft.world.level.levelgen.structure.Structure;
//? if >=1.21.11
//~ import net.minecraft.util.Util;
//? else
import net.minecraft.Util;
//? end
import woldan.thalassa.Switch;
import woldan.thalassa.core.Lanes;

public final class ChunkSteps {
    /** One building, found by the chunk it starts in. */
    private record Building(Structure structure, long start) {
    }

    /** What has a ChunkSteps, the chunk map of every dimension. */
    public interface Owner {
        ChunkSteps thalassa$steps();
    }

    static {
        // The game fills these tables when somebody asks for the first time and shows them to others half filled. Here nobody else asks yet
        for (OctahedralGroup turn : OctahedralGroup.values()) {
            turn.rotate(Direction.NORTH);
        }
    }

    /** Set while a step that was taken over is handed back to the game, so it is not taken over again. */
    private static final ThreadLocal<Boolean> RETURNED = ThreadLocal.withInitial(() -> false);
    private final Lanes lanes = new Lanes(Util.backgroundExecutor());

    /** True once after every start of a step from here. */
    public static boolean returned() {
        boolean returned = RETURNED.get();
        if (returned) {
            RETURNED.set(false);
        }
        return returned;
    }

    private static <T> Supplier<T> back(Supplier<T> step) {
        return () -> {
            RETURNED.set(true);
            try {
                return step.get();
            } finally {
                RETURNED.set(false);
            }
        };
    }

    /**
     * Runs the step on another thread, or gives null when the game shall do it as always.
     * @param passing whether this chunk was saved after the step and only passes through
     */
    public <T> CompletableFuture<T> run(ChunkStatus status, ChunkAccess chunk, boolean passing, Supplier<CompletableFuture<T>> step) {
        if (passing && status != ChunkStatus.INITIALIZE_LIGHT) {
            return null;
        }
        if (alone(status)) {
            return CompletableFuture.supplyAsync(back(step), Util.backgroundExecutor()).thenCompose(Function.identity());
        }
        if (Switch.FEATURES.on() && (status == ChunkStatus.FEATURES || status == ChunkStatus.INITIALIZE_LIGHT)) {
            boolean decoration = status == ChunkStatus.FEATURES;
            ChunkPos pos = chunk.getPos();
            //? if >=26.1
            //~ return lanes.submit(pos.x(), pos.z(), decoration ? 1 : 0, decoration ? buildings(chunk) : Set.of(), back(step)).thenCompose(Function.identity());
            //? else
            return lanes.submit(pos.x, pos.z, decoration ? 1 : 0, decoration ? buildings(chunk) : Set.of(), back(step)).thenCompose(Function.identity());
            //? end
        }
        return null;
    }

    /** Steps that touch only their own chunk. From 26.3 on the game takes most of them side by side itself. */
    private static boolean alone(ChunkStatus status) {
        //? if <26.4
        if (status == ChunkStatus.STRUCTURE_STARTS) {
            return Switch.STARTS.on();
        }
        //? end
        //? if <26.3
        if (status == ChunkStatus.SURFACE || status == ChunkStatus.CARVERS) {
            return Switch.STEPS.on();
        }
        //? end
        return false;
    }

    private static Set<Building> buildings(ChunkAccess chunk) {
        Set<Building> found = new HashSet<>();
        chunk.getAllReferences().forEach((structure, starts) -> {
            for (LongIterator each = starts.iterator(); each.hasNext();) {
                found.add(new Building(structure, each.nextLong()));
            }
        });
        return found;
    }
}
