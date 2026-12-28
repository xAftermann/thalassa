/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * The ground that is raised or dug under the buildings near one chunk.
 * In: the boxes and joints of those buildings. Out: which of them can reach a given cell of 4 times 8 times 4 blocks.
 *
 * The game asks every box for every block. A box or joint reaches at most twelve blocks, so most answers are zero.
 * INVARIANT: only what gives exactly zero in the whole cell is left out, and the order of the rest stays, so the sum has the same last digit.
 */
//? only <1.21.9
package woldan.thalassa.noise;

import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

public final class Ground {
    private static final int REACH = 12;
    private final Beardifier.Rigid[] boxes;
    private final JigsawJunction[] joints;
    private final Beardifier.Rigid[] nearBoxes;
    private final JigsawJunction[] nearJoints;
    private int boxCount;
    private int jointCount;
    private int cellX;
    private int cellY;
    private int cellZ = Integer.MAX_VALUE;

    /** Both lists are at their start before and after. */
    public Ground(ObjectListIterator<Beardifier.Rigid> boxes, ObjectListIterator<JigsawJunction> joints) {
        this.boxes = read(boxes).toArray(Beardifier.Rigid[]::new);
        this.joints = read(joints).toArray(JigsawJunction[]::new);
        nearBoxes = new Beardifier.Rigid[this.boxes.length];
        nearJoints = new JigsawJunction[this.joints.length];
    }

    private static <T> List<T> read(ObjectListIterator<T> list) {
        List<T> all = new ArrayList<>();
        list.forEachRemaining(all::add);
        list.back(Integer.MAX_VALUE);
        return all;
    }

    public boolean empty() {
        return boxes.length == 0 && joints.length == 0;
    }

    /** Finds out what reaches the cell this block is in. */
    public void enter(int blockX, int blockY, int blockZ) {
        int x = blockX >> 2;
        int y = blockY >> 3;
        int z = blockZ >> 2;
        if (x == cellX && y == cellY && z == cellZ) {
            return;
        }
        cellX = x;
        cellY = y;
        cellZ = z;
        int lowX = (x << 2) - REACH;
        int lowY = (y << 3) - REACH;
        int lowZ = (z << 2) - REACH;
        int highX = (x << 2) + 3 + REACH;
        int highY = (y << 3) + 7 + REACH;
        int highZ = (z << 2) + 3 + REACH;
        boxCount = 0;
        for (Beardifier.Rigid one : boxes) {
            BoundingBox box = one.box();
            int floor = box.minY() + one.groundLevelDelta();
            if (box.minX() <= highX && box.maxX() >= lowX && box.minZ() <= highZ && box.maxZ() >= lowZ && Math.min(box.minY(), floor) <= highY && Math.max(box.maxY(), floor) >= lowY) {
                nearBoxes[boxCount++] = one;
            }
        }
        jointCount = 0;
        for (JigsawJunction one : joints) {
            if (one.getSourceX() <= highX && one.getSourceX() >= lowX && one.getSourceZ() <= highZ && one.getSourceZ() >= lowZ && one.getSourceGroundY() <= highY && one.getSourceGroundY() >= lowY) {
                nearJoints[jointCount++] = one;
            }
        }
    }

    public int boxCount() {
        return boxCount;
    }

    public Beardifier.Rigid box(int i) {
        return nearBoxes[i];
    }

    public int jointCount() {
        return jointCount;
    }

    public JigsawJunction joint(int i) {
        return nearJoints[i];
    }
}
