/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * A building template remembers its blocks by kind in a plain map. Chunks that are decorated at the same time share the template,
 * so only one of them may look at the map.
 */
package woldan.thalassa.mixin;

//? if fabric || neoforge && >=1.20.3
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? end
import java.util.Map;
import java.util.function.Function;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if forge || neoforge && <1.20.3
//~ import org.spongepowered.asm.mixin.injection.Redirect;
//? end

@Mixin(StructureTemplate.Palette.class)
abstract class StructureTemplatePaletteMixin {
    //? if forge || neoforge && <1.20.3
    //~ @Redirect(method = "blocks(Lnet/minecraft/world/level/block/Block;)Ljava/util/List;", at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    //~ private Object thalassa$one(Map<Object, Object> cache, Object block, Function<Object, Object> find) {
        //~ synchronized (cache) {
            //~ return cache.computeIfAbsent(block, find);
        //~ }
    //~ }
    //? else
    @WrapOperation(method = "blocks(Lnet/minecraft/world/level/block/Block;)Ljava/util/List;", at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object thalassa$one(Map<Object, Object> cache, Object block, Function<Object, Object> find, Operation<Object> game) {
        synchronized (cache) {
            return game.call(cache, block, find);
        }
    }
    //? end
}
