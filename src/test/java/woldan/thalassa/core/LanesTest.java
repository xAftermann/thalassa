// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassa.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class LanesTest {
    private static final int SIZE = 14;
    private final ExecutorService pool = Executors.newFixedThreadPool(8);

    @AfterEach
    void end() {
        pool.shutdownNow();
    }

    /** Work that depends on the order: every field around the place is mixed with the ones next to it. */
    private static void mix(long[] fields, int x, int z, int reach, long salt) {
        for (int i = -reach; i <= reach; i++) {
            for (int j = -reach; j <= reach; j++) {
                int at = Math.floorMod(x + i, SIZE) * SIZE + Math.floorMod(z + j, SIZE);
                long sum = salt;
                for (int k = -reach; k <= reach; k++) {
                    sum = sum * 31 + fields[Math.floorMod(x + k, SIZE) * SIZE + Math.floorMod(z + j, SIZE)];
                }
                fields[at] = fields[at] * 1099511628211L + sum;
            }
        }
    }

    @Test
    void sameResultAsOneThread() {
        for (int round = 0; round < 40; round++) {
            Random random = new Random(round);
            long[] serial = new long[SIZE * SIZE];
            long[] parallel = new long[SIZE * SIZE];
            long[] names = new long[4];
            long[] namesParallel = new long[4];
            Lanes lanes = new Lanes(pool);
            List<CompletableFuture<?>> all = new ArrayList<>();
            for (int i = 0; i < 400; i++) {
                // Away from the edge, there the test wraps around and places that look far are not
                int x = 2 + random.nextInt(SIZE - 4);
                int z = 2 + random.nextInt(SIZE - 4);
                int reach = random.nextInt(3);
                int name = random.nextInt(12);
                long salt = random.nextLong();
                Runnable one = () -> {
                    mix(serial, x, z, reach, salt);
                    if (name < 4) {
                        names[name] = names[name] * 31 + salt;
                    }
                };
                one.run();
                all.add(lanes.submit(x, z, reach, name < 4 ? Set.of(name) : Set.of(), () -> {
                    mix(parallel, x, z, reach, salt);
                    if (name < 4) {
                        namesParallel[name] = namesParallel[name] * 31 + salt;
                    }
                    return null;
                }));
            }
            CompletableFuture.allOf(all.toArray(CompletableFuture[]::new)).join();
            assertArrayEquals(serial, parallel);
            assertArrayEquals(names, namesParallel);
            assertEquals(0, lanes.size());
        }
    }

    @Test
    void farWorkRunsAtTheSameTime() throws InterruptedException {
        Lanes lanes = new Lanes(pool);
        CountDownLatch both = new CountDownLatch(2);
        for (int i = 0; i < 2; i++) {
            lanes.submit(i * 3, 0, 1, Set.of(), () -> {
                both.countDown();
                try {
                    return both.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    return false;
                }
            });
        }
        assertTrue(both.await(5, TimeUnit.SECONDS));
    }

    @Test
    void failedWorkDoesNotBlockTheNext() {
        Lanes lanes = new Lanes(pool);
        CompletableFuture<Object> broken = lanes.submit(0, 0, 1, Set.of(), () -> {
            throw new IllegalStateException("on purpose");
        });
        CompletableFuture<Integer> next = lanes.submit(0, 0, 1, Set.of(), () -> 7);
        assertEquals(7, next.join());
        assertThrows(CompletionException.class, broken::join);
        assertEquals(0, lanes.size());
    }

    @Test
    void closedExecutorAnswersWithAnError() {
        Lanes lanes = new Lanes(work -> {
            throw new RejectedExecutionException("closed");
        });
        CompletableFuture<Integer> answer = lanes.submit(0, 0, 1, Set.of(), () -> 7);
        assertTrue(answer.isCompletedExceptionally());
        assertEquals(0, lanes.size());
    }
}
