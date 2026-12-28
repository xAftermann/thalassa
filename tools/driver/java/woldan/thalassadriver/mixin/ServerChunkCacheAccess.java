// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver.mixin;

import java.util.concurrent.CompletableFuture;
//? if >=1.20.5
import net.minecraft.server.level.ChunkResult;
//? else
//~ import com.mojang.datafixers.util.Either;
//~ import net.minecraft.server.level.ChunkHolder;
//? end
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.20.5
import net.minecraft.world.level.chunk.status.ChunkStatus;
//? else
//~ import net.minecraft.world.level.chunk.ChunkStatus;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerChunkCache.class)
public interface ServerChunkCacheAccess {
    /** Asks for a chunk without waiting for it. */
    @Invoker("getChunkFutureMainThread")
    //? if >=1.20.5
    CompletableFuture<ChunkResult<ChunkAccess>> driver$ask(int x, int z, ChunkStatus status, boolean make);
    //? else
    //~ CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> driver$ask(int x, int z, ChunkStatus status, boolean make);
    //? end
}
