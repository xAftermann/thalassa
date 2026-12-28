/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Picks biomes with ClosestBox. The tree itself is still built by the game.
 */
//? only <26.3
package woldan.thalassa.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;
import woldan.thalassa.noise.ClosestBox;

@Mixin(Climate.ParameterList.class)
abstract class ParameterListMixin<T> {
    @Shadow
    @Final
    private Climate.RTree<T> index;
    @Unique
    private volatile ClosestBox thalassa$tree;
    @Unique
    private List<T> thalassa$values;

    @Inject(method = "findValueIndex(Lnet/minecraft/world/level/biome/Climate$TargetPoint;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true)
    private void thalassa$find(Climate.TargetPoint point, CallbackInfoReturnable<T> answer) {
        if (!Switch.BIOMES.on()) {
            return;
        }
        ClosestBox tree = thalassa$tree;
        if (tree == null) {
            tree = thalassa$build();
        }
        answer.setReturnValue(thalassa$values.get(
                tree.find(point.temperature(), point.humidity(), point.continentalness(), point.erosion(), point.depth(), point.weirdness(), 0)));
    }

    @Unique
    private synchronized ClosestBox thalassa$build() {
        if (thalassa$tree == null) {
            List<T> values = new ArrayList<>();
            ClosestBox tree = new ClosestBox(thalassa$box(index.root, values));
            // The list first, other threads look at the tree
            thalassa$values = values;
            thalassa$tree = tree;
        }
        return thalassa$tree;
    }

    @Unique
    private static <T> ClosestBox.Box thalassa$box(Climate.RTree.Node<T> node, List<T> values) {
        long[] low = new long[7];
        long[] high = new long[7];
        for (int i = 0; i < 7; i++) {
            low[i] = node.parameterSpace[i].min();
            high[i] = node.parameterSpace[i].max();
        }
        List<ClosestBox.Box> below = new ArrayList<>();
        if (node instanceof Climate.RTree.SubTree<T> tree) {
            for (Climate.RTree.Node<T> child : tree.children) {
                below.add(thalassa$box(child, values));
            }
        } else {
            values.add(((Climate.RTree.Leaf<T>) node).value);
        }
        return new ClosestBox.Box(low, high, below);
    }
}
