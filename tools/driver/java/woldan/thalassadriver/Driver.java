// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.20.5
import net.minecraft.world.level.chunk.status.ChunkStatus;
//? else
//~ import net.minecraft.world.level.chunk.ChunkStatus;
//? end
import woldan.thalassadriver.mixin.ServerChunkCacheAccess;

/**
 * Plays the steps of script.txt in the real client and writes what it finds as lines that start with [T].
 * One line is one step, see run() for the words. Only for tests, never part of the jar.
 */
public final class Driver {
    private static ArrayDeque<String> steps;
    private static int age;
    private static long pressed;
    private static long joined;
    private static int worlds;
    private static CompletableFuture<Void> busy;
    private static Batch batch;
    private static int round;
    private static int pause;
    private static final Map<String, double[]> SUMS = new HashMap<>();

    private Driver() {
    }

    static void log(String text) {
        System.out.println("[T] " + text);
    }

    public static void tick(Minecraft mc) {
        if (steps == null) {
            if (Game.loading(mc)) {
                return;
            }
            try {
                steps = new ArrayDeque<>(Files.readAllLines(Path.of("script.txt")).stream().map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList());
            } catch (IOException e) {
                log("BAD no script " + e);
                mc.stop();
                return;
            }
        }
        String step = steps.peek();
        if (step == null) {
            log("finished");
            mc.stop();
            return;
        }
        boolean done;
        try {
            done = run(mc, step.split(" "), age++);
        } catch (Exception | LinkageError e) {
            log("BAD " + step + ": " + e);
            e.printStackTrace(System.out);
            done = true;
            busy = null;
        }
        if (done) {
            steps.poll();
            age = 0;
        }
    }

    private static double since(long from) {
        return (System.nanoTime() - from) / 1e6;
    }

    /** Runs work on the server thread and waits for it over as many client ticks as it needs. */
    private static boolean server(Minecraft mc, Consumer<ServerLevel> work, ServerLevel level) {
        if (busy == null) {
            busy = CompletableFuture.runAsync(() -> work.accept(level), mc.getSingleplayerServer());
        }
        if (!busy.isDone()) {
            return false;
        }
        CompletableFuture<Void> result = busy;
        busy = null;
        result.join();
        return true;
    }

    /** Turns switches of the mod while the game runs, by reflection because the driver also works without the mod. */
    private static void turn(String names, boolean on) throws ReflectiveOperationException {
        Class<?> type = Class.forName("woldan.thalassa.Switch");
        Field key = type.getDeclaredField("key");
        Field state = type.getDeclaredField("on");
        key.setAccessible(true);
        state.setAccessible(true);
        List<String> wanted = List.of(names.split("\\+"));
        int found = 0;
        for (Object one : type.getEnumConstants()) {
            if (names.equals("all") || wanted.contains((String) key.get(one))) {
                state.setBoolean(one, on);
                found++;
            }
        }
        if (found == 0) {
            throw new IllegalArgumentException("no switch " + names);
        }
    }

    private static List<ChunkAccess> all(ServerLevel level, int x, int z, int n, ChunkStatus status) {
        ServerChunkCacheAccess source = (ServerChunkCacheAccess) level.getChunkSource();
        var asked = new ArrayList<>(List.of(source.driver$ask(x, z, status, true)));
        for (int i = 1; i < n * n; i++) {
            asked.add(source.driver$ask(x + i % n, z + i / n, status, true));
        }
        while (!asked.stream().allMatch(CompletableFuture::isDone)) {
            if (!level.getChunkSource().pollTask()) {
                LockSupport.parkNanos(100_000);
            }
        }
        return asked.stream().map(Game::of).toList();
    }

    private static ServerLevel level(Minecraft mc, String[] words, int at) {
        String name = words.length > at ? words[at] : "overworld";
        return mc.getSingleplayerServer().getLevel(name.equals("nether") ? Level.NETHER : name.equals("end") ? Level.END : Level.OVERWORLD);
    }

    private static boolean run(Minecraft mc, String[] words, int t) throws Exception {
        switch (words[0]) {
            case "create" -> {
                // create seed: makes a world and says how long every part took
                if (t == 0) {
                    pressed = System.nanoTime();
                    joined = 0;
                    // INVARIANT: every world has its own folder, or the second one would only read what the first one saved
                    Game.create(mc, "test" + words[1] + "x" + ++worlds, Long.parseLong(words[1]));
                    return false;
                }
                if (joined == 0 && mc.level != null && mc.player != null) {
                    joined = System.nanoTime();
                    log(String.format(Locale.ROOT, "joined %s after %.0f ms", words[1], since(pressed)));
                }
                if (joined == 0 || Game.screen(mc)) {
                    return false;
                }
                log(String.format(Locale.ROOT, "playing %s after %.0f ms", words[1], since(pressed)));
                return true;
            }
            case "view" -> {
                // view: waits until every chunk in view has arrived, counted from the button that made the world
                int view = mc.options.getEffectiveRenderDistance() - 1;
                for (int i = -view; i <= view; i++) {
                    for (int j = -view; j <= view; j++) {
                        if (i * i + j * j <= view * view && !mc.level.getChunkSource().hasChunk(Game.x(mc.player.chunkPosition()) + i, Game.z(mc.player.chunkPosition()) + j)) {
                            return false;
                        }
                    }
                }
                log(String.format(Locale.ROOT, "view %d complete after %.0f ms", view + 1, since(pressed)));
                return true;
            }
            case "leave" -> {
                if (t == 0) {
                    Game.leave(mc);
                }
                return t > 40 && mc.level == null;
            }
            case "wait" -> {
                return t >= Integer.parseInt(words[1]);
            }
            case "area" -> {
                // area name x z n [dimension]: makes n times n chunks all at once, like a view that opens, and says how long one takes
                if (batch == null) {
                    batch = new Batch(level(mc, words, 5), Integer.parseInt(words[2]) >> 4, Integer.parseInt(words[3]) >> 4, Integer.parseInt(words[4]));
                }
                if (!batch.done(mc)) {
                    return false;
                }
                int n = batch.n;
                log(String.format(Locale.ROOT, "area %s: %d chunks in %.0f ms, %.2f ms and %.1f ms of work each", words[1], n * n, batch.took, batch.took / n / n, batch.worked / n / n));
                batch = null;
                return true;
            }
            case "versus" -> {
                // versus switches x z n rounds first|second [dimension]: areas in turn with and without some switches of Thalassa (joined by +)
                // The second pass, in a new world with the same seed, does it the other way around, so both sides make the same land
                int rounds = Integer.parseInt(words[5]);
                boolean second = words[6].equals("second");
                int n = Integer.parseInt(words[4]);
                if (t < pause) {
                    return false;
                }
                if (batch == null) {
                    // with, without, without, with
                    boolean with = (round % 4 == 0 || round % 4 == 3) != second;
                    turn(words[1], with);
                    batch = new Batch(level(mc, words, 7), (Integer.parseInt(words[2]) >> 4) + round * (n + 48), Integer.parseInt(words[3]) >> 4, n);
                }
                if (!batch.done(mc)) {
                    return false;
                }
                int side = (round % 4 == 0 || round % 4 == 3) != second ? 0 : 1;
                double[] sums = SUMS.computeIfAbsent(words[1], key -> new double[4]);
                sums[side * 2] += batch.took;
                sums[side * 2 + 1] += batch.worked;
                batch = null;
                // Time to put the last area away
                pause = t + 20;
                if (++round < rounds * 4) {
                    return false;
                }
                turn(words[1], true);
                round = 0;
                pause = 0;
                if (!second) {
                    return true;
                }
                double all = rounds * 4.0 * n * n;
                log(String.format(Locale.ROOT, "versus %s: with %.2f ms and %.1f ms of work, without %.2f ms and %.1f ms of work for a chunk, %+.1f%% and %+.1f%%",
                        words[1], sums[0] / all, sums[1] / all, sums[2] / all, sums[3] / all, (sums[0] / sums[2] - 1) * 100, (sums[1] / sums[3] - 1) * 100));
                return true;
            }
            case "single" -> {
                // single name x z n [dimension]: the same one chunk after the other, always in the same order, and writes them down
                return server(mc, level -> {
                    int n = Integer.parseInt(words[4]);
                    int cx = Integer.parseInt(words[2]) >> 4;
                    int cz = Integer.parseInt(words[3]) >> 4;
                    long began = System.nanoTime();
                    List<ChunkAccess> chunks = new ArrayList<>();
                    for (int i = 0; i < n * n; i++) {
                        chunks.add(level.getChunk(cx + i % n, cz + i / n));
                    }
                    double took = since(began);
                    Record.write(level, chunks, Path.of("chunks-" + words[1] + ".bin"));
                    log(String.format(Locale.ROOT, "single %s: %d chunks in %.0f ms, %.2f ms each", words[1], n * n, took, took / n / n));
                }, level(mc, words, 5));
            }
            case "carved" -> {
                // carved name x z n [dimension]: chunks before trees and ores, where the game itself always gives the same blocks
                return server(mc, level -> {
                    int n = Integer.parseInt(words[4]);
                    int cx = Integer.parseInt(words[2]) >> 4;
                    int cz = Integer.parseInt(words[3]) >> 4;
                    List<ChunkAccess> chunks = new ArrayList<>();
                    for (int i = 0; i < n * n; i++) {
                        chunks.add(level.getChunk(cx + i % n, cz + i / n, Game.CARVED, true));
                    }
                    Record.write(level, chunks, Path.of("chunks-" + words[1] + ".bin"));
                    log("carved " + words[1] + ": " + n * n + " chunks");
                }, level(mc, words, 5));
            }
            case "ordered" -> {
                // ordered name x z n [dimension]: everything up to the caves first, then all decoration asked for in one fixed order and at once,
                // then the finished chunks. The game takes the same order every time, so the result has to be the same with every number of threads
                return server(mc, level -> {
                    int n = Integer.parseInt(words[4]);
                    int cx = Integer.parseInt(words[2]) >> 4;
                    int cz = Integer.parseInt(words[3]) >> 4;
                    long began = System.nanoTime();
                    all(level, cx - 2, cz - 2, n + 4, Game.CARVED);
                    double carved = since(began);
                    List<ChunkAccess> decorated = all(level, cx - 1, cz - 1, n + 2, ChunkStatus.FEATURES);
                    double took = since(began);
                    Record.write(level, decorated, Path.of("chunks-" + words[1] + "-features.bin"));
                    Record.write(level, all(level, cx, cz, n, ChunkStatus.FULL), Path.of("chunks-" + words[1] + ".bin"));
                    log(String.format(Locale.ROOT, "ordered %s: %d chunks, to the caves %.0f ms, decoration %.0f ms", words[1], n * n, carved, took - carved));
                }, level(mc, words, 5));
            }
            case "record" -> {
                // record name x z n [dimension]: writes down chunks that are there already, made by "area" before
                return server(mc, level -> {
                    int n = Integer.parseInt(words[4]);
                    int cx = Integer.parseInt(words[2]) >> 4;
                    int cz = Integer.parseInt(words[3]) >> 4;
                    List<ChunkAccess> chunks = new ArrayList<>();
                    for (int i = 0; i < n * n; i++) {
                        chunks.add(level.getChunk(cx + i % n, cz + i / n));
                    }
                    Record.write(level, chunks, Path.of("chunks-" + words[1] + ".bin"));
                    log("recorded " + words[1]);
                }, level(mc, words, 5));
            }
            default -> throw new IllegalArgumentException("no such step");
        }
    }
}
