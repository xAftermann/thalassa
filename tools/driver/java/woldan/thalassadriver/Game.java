// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver;

import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
//? if >=1.20.5
import net.minecraft.server.level.ChunkResult;
//? else
//~ import com.mojang.datafixers.util.Either;
//~ import net.minecraft.server.level.ChunkHolder;
//? end
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
//? if <1.21.11
import net.minecraft.world.level.GameRules;
//? elif <26.1
//~ import net.minecraft.world.level.gamerules.GameRules;
//? end
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.20.5
import net.minecraft.world.level.chunk.status.ChunkStatus;
//? else
//~ import net.minecraft.world.level.chunk.ChunkStatus;
//? end
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Everything the driver needs that has another name or shape in some versions. */
final class Game {
    //? if <1.21.5
    private static final TicketType<ChunkPos> TICKET = TicketType.create("thalassadriver", Comparator.comparingLong(ChunkPos::toLong));
    //? elif <1.21.9
    //~ private static final TicketType TICKET = new TicketType(0L, false, TicketType.TicketUse.LOADING_AND_SIMULATION);
    //? else
    //~ private static final TicketType TICKET = new TicketType(0L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
    //? end
    /** The last step in which a chunk changes only itself. */
    //? if >=26.3
    //~ static final ChunkStatus CARVED = ChunkStatus.TERRAIN;
    //? else
    static final ChunkStatus CARVED = ChunkStatus.CARVERS;
    //? end

    private Game() {
    }

    static boolean loading(Minecraft mc) {
        //? if >=26.2
        //~ return mc.gui.screen() == null && mc.level == null || mc.gui.overlay() != null;
        //? else
        return mc.screen == null && mc.level == null || mc.getOverlay() != null;
        //? end
    }

    static boolean screen(Minecraft mc) {
        //? if >=26.2
        //~ return mc.gui.screen() != null;
        //? else
        return mc.screen != null;
        //? end
    }

    static void create(Minecraft mc, String name, long seed) {
        //? if >=26.1
        //~ LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
        //? elif >=1.21.2
        //~ LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
        //? else
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        //? end
        WorldOptions options = new WorldOptions(seed, true, false);
        Screen from = new TitleScreen();
        //? if >=1.20.3
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createNormalWorldDimensions, from);
        //? else
        //~ mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createNormalWorldDimensions);
        //? end
    }

    static void leave(Minecraft mc) {
        //? if >=1.21.9
        //~ mc.disconnectFromWorld(Component.literal("done"));
        //~ mc.setScreenAndShow(new TitleScreen());
        //? elif >=1.21.6
        //~ mc.level.disconnect(Component.literal("done"));
        //~ mc.disconnectWithSavingScreen();
        //~ mc.setScreen(new TitleScreen());
        //? elif >=1.20.2
        mc.level.disconnect();
        mc.disconnect(new TitleScreen());
        mc.setScreen(new TitleScreen());
        //? else
        //~ mc.level.disconnect();
        //~ mc.clearLevel(new TitleScreen());
        //~ mc.setScreen(new TitleScreen());
        //? end
    }

    static int x(ChunkPos pos) {
        //? if >=26.1
        //~ return pos.x();
        //? else
        return pos.x;
        //? end
    }

    static int z(ChunkPos pos) {
        //? if >=26.1
        //~ return pos.z();
        //? else
        return pos.z;
        //? end
    }

    static void hold(ServerChunkCache source, ChunkPos pos) {
        //? if >=1.21.5
        //~ source.addTicketWithRadius(TICKET, pos, 0);
        //? else
        source.addRegionTicket(TICKET, pos, 0, pos);
        //? end
    }

    static void drop(ServerChunkCache source, ChunkPos pos) {
        //? if >=1.21.5
        //~ source.removeTicketWithRadius(TICKET, pos, 0);
        //? else
        source.removeRegionTicket(TICKET, pos, 0, pos);
        //? end
    }

    //? if >=1.20.5
    static ChunkAccess of(CompletableFuture<ChunkResult<ChunkAccess>> answer) {
        return answer.join().orElseThrow(() -> new IllegalStateException("a chunk is missing"));
    }
    //? else
    //~ static ChunkAccess of(CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> answer) {
        //~ return answer.join().left().orElseThrow(() -> new IllegalStateException("a chunk is missing"));
    //~ }
    //? end

    static boolean lit(ChunkAccess chunk) {
        //? if >=1.21
        return chunk.getPersistedStatus().isOrAfter(ChunkStatus.LIGHT);
        //? else
        //~ return chunk.getStatus().isOrAfter(ChunkStatus.LIGHT);
        //? end
    }

    static int lowest(ServerLevel level) {
        //? if >=1.21.2
        //~ return level.getMinSectionY();
        //? else
        return level.getMinSection();
        //? end
    }

    static CompoundTag saved(ServerLevel level, ChunkAccess chunk, BlockPos place) {
        //? if >=1.20.5
        return chunk.getBlockEntityNbtForSaving(place, level.registryAccess());
        //? else
        //~ return chunk.getBlockEntityNbtForSaving(place);
        //? end
    }

    static String biome(ChunkAccess chunk, int section, int x, int y, int z) {
        //? if >=26.4
        //~ Holder<Biome> biome = chunk.getSections()[section].getBiome(x << 2, y << 2, z << 2);
        //? else
        Holder<Biome> biome = chunk.getSections()[section].getNoiseBiome(x, y, z);
        //? end
        //? if >=1.21.11
        //~ return biome.unwrapKey().orElseThrow().identifier().toString();
        //? else
        return biome.unwrapKey().orElseThrow().location().toString();
        //? end
    }

    static String name(ServerLevel level, Structure structure) {
        //? if >=1.21.2
        //~ return String.valueOf(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure));
        //? else
        return String.valueOf(level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure));
        //? end
    }
}
