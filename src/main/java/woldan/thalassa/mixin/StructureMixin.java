/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * Lets several buildings be planned at the same time, each in its own chunk.
 * INVARIANT: strongholds and nether fortresses count their rooms in lists all of them share, and nobody knows what the buildings of other
 * mods share. All of these wait for each other.
 */
//? only <26.4
package woldan.thalassa.mixin;

import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
//? if >=26.3
//~ import net.minecraft.world.level.biome.Climate;
//? end
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import woldan.thalassa.Switch;

@Mixin(Structure.class)
abstract class StructureMixin {
    @Unique
    private static final Object THALASSA$ONE_BY_ONE = new Object();

    @Unique
    private boolean thalassa$shares() {
        // On Fabric the classes of the game keep this package also under their other names
        return Switch.STARTS.on() && !Thread.holdsLock(THALASSA$ONE_BY_ONE)
                && (!getClass().getName().startsWith("net.minecraft.") || (Object) this instanceof StrongholdStructure || (Object) this instanceof NetherFortressStructure);
    }

    //? if >=26.3
    //~ @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    //~ private void thalassa$wait(Holder<Structure> self, ResourceKey<Level> dimension, RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, Climate.Sampler climate, RandomState random, StructureTemplateManager templates,
            //~ long seed, ChunkPos pos, int references, LevelHeightAccessor heights, Predicate<Holder<Biome>> allowed, CallbackInfoReturnable<StructureStart> answer) {
        //~ if (thalassa$shares()) {
            //~ synchronized (THALASSA$ONE_BY_ONE) {
                //~ answer.setReturnValue(((Structure) (Object) this).generate(self, dimension, registries, generator, biomes, climate, random, templates, seed, pos, references, heights, allowed));
            //~ }
        //~ }
    //~ }
    //? elif >=1.21.4
    //~ @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    //~ private void thalassa$wait(Holder<Structure> self, ResourceKey<Level> dimension, RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, RandomState random, StructureTemplateManager templates,
            //~ long seed, ChunkPos pos, int references, LevelHeightAccessor heights, Predicate<Holder<Biome>> allowed, CallbackInfoReturnable<StructureStart> answer) {
        //~ if (thalassa$shares()) {
            //~ synchronized (THALASSA$ONE_BY_ONE) {
                //~ answer.setReturnValue(((Structure) (Object) this).generate(self, dimension, registries, generator, biomes, random, templates, seed, pos, references, heights, allowed));
            //~ }
        //~ }
    //~ }
    //? else
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void thalassa$wait(RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, RandomState random, StructureTemplateManager templates,
            long seed, ChunkPos pos, int references, LevelHeightAccessor heights, Predicate<Holder<Biome>> allowed, CallbackInfoReturnable<StructureStart> answer) {
        if (thalassa$shares()) {
            synchronized (THALASSA$ONE_BY_ONE) {
                answer.setReturnValue(((Structure) (Object) this).generate(registries, generator, biomes, random, templates, seed, pos, references, heights, allowed));
            }
        }
    }
    //? end
}
