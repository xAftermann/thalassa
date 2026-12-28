/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Runs work on many threads and still gives the result of one thread.
 * In: work with a place, how far around that place it reads and writes, and names of other things it changes. Out: a future.
 *
 * Two pieces of work that touch each other run in the order they came in. All others may run at the same time.
 * INVARIANT: work that shares a place or a name never overlaps in time, so it sees the world as if everything ran one after the other.
 */
package woldan.thalassa.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

public final class Lanes {
    private final Executor executor;
    private final List<Entry> open = new ArrayList<>();

    private record Entry(int x, int z, int reach, Set<?> names, CompletableFuture<Void> end) {
        boolean touches(int otherX, int otherZ, int otherReach, Set<?> otherNames) {
            int distance = Math.max(Math.abs(x - otherX), Math.abs(z - otherZ));
            return distance <= reach + otherReach || !names.isEmpty() && !otherNames.isEmpty() && !Collections.disjoint(names, otherNames);
        }
    }

    public Lanes(Executor executor) {
        this.executor = executor;
    }

    /**
     * Starts the work as soon as everything that came before and touches it is done. Work that fails counts as done.
     * The answer is complete only after the work has left its lane, so whoever waits for it may add more at once.
     */
    public <T> CompletableFuture<T> submit(int x, int z, int reach, Set<?> names, Supplier<T> work) {
        CompletableFuture<T> answer = new CompletableFuture<>();
        Entry entry = new Entry(x, z, reach, names, new CompletableFuture<>());
        List<CompletableFuture<Void>> before = new ArrayList<>();
        synchronized (open) {
            for (Entry other : open) {
                if (other.touches(x, z, reach, names)) {
                    before.add(other.end);
                }
            }
            open.add(entry);
        }
        CompletableFuture<Void> ready = CompletableFuture.allOf(before.toArray(CompletableFuture[]::new));
        try {
            ready.thenRunAsync(() -> run(entry, work, answer), executor).exceptionally(error -> {
                // Only when the executor takes no more work, the game is about to end then
                leave(entry);
                answer.completeExceptionally(error);
                return null;
            });
        } catch (RuntimeException e) {
            leave(entry);
            answer.completeExceptionally(e);
        }
        return answer;
    }

    private <T> void run(Entry entry, Supplier<T> work, CompletableFuture<T> answer) {
        T result = null;
        Throwable error = null;
        try {
            result = work.get();
        } catch (Throwable e) {
            error = e;
        }
        leave(entry);
        if (error == null) {
            answer.complete(result);
        } else {
            answer.completeExceptionally(error);
        }
    }

    private void leave(Entry entry) {
        synchronized (open) {
            open.remove(entry);
        }
        entry.end.complete(null);
    }

    /** How much work has not ended yet. */
    public int size() {
        synchronized (open) {
            return open.size();
        }
    }
}
