// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
//
// Reads a flight recording of the test client and prints what the threads that make chunks spend their time on:
//   java tools/Workers.java build/play/runs/<run>/flight.jfr [least percent] [method to begin with]
// First how much every step of a chunk costs, then the methods with all they call, then the methods alone.

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedMethod;
import jdk.jfr.consumer.RecordingFile;

public final class Workers {
    private static final Map<String, String> NAMES = new HashMap<>();
    private static final Set<String> STEPS = Set.of("generateStructureStarts", "generateStructureReferences", "generateBiomes", "generateNoise", "doFill", "fillBiomesFromNoise", "generateSurface",
            "generateCarvers", "generateFeatures", "initializeLight", "light", "generateSpawn", "runLightUpdates", "tickServer", "scheduleChunkLoad");

    private Workers() {
    }

    public static void main(String[] args) throws Exception {
        double least = args.length > 1 ? Double.parseDouble(args[1]) : 1;
        String begin = args.length > 2 ? args[2] : null;
        learn();
        Map<String, Long> steps = new HashMap<>();
        Map<String, Long> within = new HashMap<>();
        Map<String, Long> self = new HashMap<>();
        long total = 0;
        try (RecordingFile file = new RecordingFile(Path.of(args[0]))) {
            while (file.hasMoreEvents()) {
                RecordedEvent event = file.readEvent();
                if (!event.getEventType().getName().equals("jdk.ExecutionSample") || event.getStackTrace() == null) {
                    continue;
                }
                String thread = String.valueOf(event.getThread("sampledThread").getJavaName());
                if (!thread.startsWith("Worker-Main") && !thread.startsWith("Server thread") && !thread.startsWith("c2me")) {
                    continue;
                }
                List<String> names = event.getStackTrace().getFrames().stream().map(RecordedFrame::getMethod).map(Workers::name).toList();
                int first = names.size();
                if (begin != null && (first = names.lastIndexOf(begin) + 1) == 0) {
                    continue;
                }
                total++;
                String step = "other " + thread.replaceAll("[-0-9]+$", "");
                for (int i = 0; i < first; i++) {
                    String method = names.get(i).substring(names.get(i).lastIndexOf('.') + 1);
                    if (STEPS.contains(method)) {
                        step = method;
                    }
                }
                steps.merge(step, 1L, Long::sum);
                new HashSet<>(names.subList(0, first)).forEach(name -> within.merge(name, 1L, Long::sum));
                self.merge(names.get(0), 1L, Long::sum);
            }
        }
        System.out.println(total + " samples");
        top("steps", steps, total, least / 4);
        top("with everything below", within, total, least);
        top("alone", self, total, least);
    }

    private static void top(String title, Map<String, Long> map, long total, double least) {
        System.out.println("-- " + title);
        map.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).takeWhile(e -> e.getValue() * 100.0 / total >= least)
                .forEach(e -> System.out.printf(Locale.ROOT, "%5.1f%% %6d %s%n", e.getValue() * 100.0 / total, e.getValue(), e.getKey()));
    }

    /** Fabric runs with other names, they are translated back with the ones Gradle has in its cache. */
    private static void learn() throws Exception {
        File[] folders = new File(System.getProperty("user.home"), ".gradle/caches/fabric-loom/1.21.1").listFiles();
        for (File folder : folders == null ? new File[0] : folders) {
            Path file = folder.toPath().resolve("mappings.tiny");
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file)) {
                    String[] words = line.strip().split("\t");
                    if (words[0].equals("c") && words.length > 3) {
                        NAMES.put(words[2].substring(words[2].lastIndexOf('/') + 1), words[3].substring(words[3].lastIndexOf('/') + 1));
                    } else if (words[0].equals("m") && words.length > 4) {
                        NAMES.putIfAbsent(words[3], words[4]);
                    }
                }
                return;
            }
        }
    }

    private static String name(RecordedMethod method) {
        String type = method.getType().getName();
        type = type.substring(type.lastIndexOf('.') + 1);
        return NAMES.getOrDefault(type, type) + "." + NAMES.getOrDefault(method.getName(), method.getName());
    }
}
