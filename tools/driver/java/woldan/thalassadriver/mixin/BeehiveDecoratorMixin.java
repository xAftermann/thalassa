// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
//? only <1.21.2
package woldan.thalassadriver.mixin;

import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if forge || neoforge && <1.20.3
//~ import org.spongepowered.asm.mixin.injection.Redirect;
//? else
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? end

/** The game puts bee nests at a side it rolls without the seed, so no two worlds are the same, up to 1.21.1. For comparisons the roll is fixed. */
@Mixin(BeehiveDecorator.class)
abstract class BeehiveDecoratorMixin {
    //? if forge || neoforge && <1.20.3
    //~ @Redirect(method = "place", at = @At(value = "INVOKE", target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
    //~ private void driver$shuffle(List<?> list) {
        //~ Collections.shuffle(list, new Random(list.hashCode()));
    //~ }
    //? else
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
    private void driver$shuffle(List<?> list, Operation<Void> game) {
        Collections.shuffle(list, new Random(list.hashCode()));
    }
    //? end
}
