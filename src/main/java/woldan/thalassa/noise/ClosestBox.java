/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Finds the entry that is closest to a point with seven numbers, the way the game picks a biome.
 * In: a tree of boxes, every box holds the boxes below it. Out: the number of the closest leaf.
 *
 * It walks the tree in the order of the game and starts from the last answer of the same thread like the game, so it picks the same leaf
 * when two are equally far away. It is faster because it lies in one array and stops adding as soon as a box is too far away.
 */
//? only <26.3
package woldan.thalassa.noise;

import java.util.ArrayList;
import java.util.List;

public final class ClosestBox {
    private static final int SIZE = 7;

    /** A box with its smallest and largest number for each of the seven, and either boxes below it or none. */
    public record Box(long[] low, long[] high, List<Box> below) {
    }

    /** What a thread keeps between two searches. */
    private static final class Trace {
        final long[] point = new long[SIZE];
        int last = -1;
        int best;
        long distance;
    }

    /** For every box fourteen numbers, low and high in turn. */
    private final long[] bounds;
    /** The first box below, or -1 for a leaf. Boxes with the same parent lie next to each other. */
    private final int[] first;
    private final int[] count;
    private final int[] leaf;
    private final ThreadLocal<Trace> traces = ThreadLocal.withInitial(Trace::new);

    /** Leaves get their numbers in the order in which they are found, box by box from the first to the last below. */
    public ClosestBox(Box root) {
        List<Box> all = new ArrayList<>(List.of(root));
        List<Integer> starts = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            List<Box> below = all.get(i).below;
            starts.add(below.isEmpty() ? -1 : all.size());
            all.addAll(below);
        }
        bounds = new long[all.size() * SIZE * 2];
        first = starts.stream().mapToInt(Integer::intValue).toArray();
        count = all.stream().mapToInt(box -> box.below.size()).toArray();
        leaf = new int[all.size()];
        for (int i = 0; i < all.size(); i++) {
            for (int j = 0; j < SIZE; j++) {
                bounds[(i * SIZE + j) * 2] = all.get(i).low[j];
                bounds[(i * SIZE + j) * 2 + 1] = all.get(i).high[j];
            }
        }
        number(0, 0);
    }

    private int number(int box, int next) {
        if (first[box] < 0) {
            leaf[box] = next;
            return next + 1;
        }
        for (int i = 0; i < count[box]; i++) {
            next = number(first[box] + i, next);
        }
        return next;
    }

    public int find(long a, long b, long c, long d, long e, long f, long g) {
        Trace trace = traces.get();
        long[] point = trace.point;
        point[0] = a;
        point[1] = b;
        point[2] = c;
        point[3] = d;
        point[4] = e;
        point[5] = f;
        point[6] = g;
        trace.best = trace.last;
        trace.distance = trace.last < 0 ? Long.MAX_VALUE : distance(trace.last, point, Long.MAX_VALUE);
        if (first[0] < 0) {
            trace.best = 0;
        } else {
            search(0, trace);
        }
        trace.last = trace.best;
        return leaf[trace.best];
    }

    private void search(int box, Trace trace) {
        int from = first[box];
        int to = from + count[box];
        for (int i = from; i < to; i++) {
            long distance = distance(i, trace.point, trace.distance);
            if (distance < trace.distance) {
                if (first[i] < 0) {
                    trace.distance = distance;
                    trace.best = i;
                } else {
                    search(i, trace);
                }
            }
        }
    }

    /** The exact distance if it is less than the limit, else any number that is not less. */
    private long distance(int box, long[] point, long limit) {
        long sum = 0;
        int at = box * SIZE * 2;
        for (int i = 0; i < SIZE; i++, at += 2) {
            long over = point[i] - bounds[at + 1];
            long side = over > 0 ? over : Math.max(bounds[at] - point[i], 0);
            sum += side * side;
            if (sum >= limit) {
                return sum;
            }
        }
        return sum;
    }
}
