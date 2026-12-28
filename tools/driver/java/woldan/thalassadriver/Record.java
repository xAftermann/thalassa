// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Writes down all a chunk consists of. A record is x, z, the number of blocks, two bytes for every block and then one checksum each
 * for biomes, height maps, light, chests and the like, structures, and places that wait for their first tick. tools/compare.py reads it.
 */
final class Record {
    private Record() {
    }

    static void write(ServerLevel level, List<ChunkAccess> chunks, Path file) {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 20))) {
            for (ChunkAccess chunk : chunks) {
                write(level, chunk, out);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(ServerLevel level, ChunkAccess chunk, DataOutputStream out) throws IOException {
        ChunkPos pos = chunk.getPos();
        LevelChunkSection[] sections = chunk.getSections();
        byte[] blocks = new byte[sections.length * 4096 * 2];
        long biomes = 7;
        long light = 7;
        int at = 0;
        for (int s = 0; s < sections.length; s++) {
            for (int i = 0; i < 4096; i++) {
                int id = Block.getId(sections[s].getBlockState(i & 15, i >> 8, i >> 4 & 15));
                blocks[at++] = (byte) (id >> 8);
                blocks[at++] = (byte) id;
            }
            for (int i = 0; i < 64; i++) {
                biomes = biomes * 1099511628211L + Game.biome(chunk, s, i & 3, i >> 4, i >> 2 & 3).hashCode();
            }
        }
        boolean lit = Game.lit(chunk);
        for (int s = Game.lowest(level) - 1; lit && s <= Game.lowest(level) + sections.length; s++) {
            for (LightLayer layer : LightLayer.values()) {
                DataLayer data = level.getLightEngine().getLayerListener(layer).getDataLayerData(SectionPos.of(pos, s));
                light = light * 1099511628211L + (data == null ? 0 : Arrays.hashCode(data.copy().getData()));
            }
        }
        long heights = 7;
        TreeMap<Heightmap.Types, Heightmap> maps = new TreeMap<>();
        chunk.getHeightmaps().forEach(entry -> maps.put(entry.getKey(), entry.getValue()));
        for (Map.Entry<Heightmap.Types, Heightmap> entry : maps.entrySet()) {
            heights = heights * 1099511628211L + entry.getKey().toString().hashCode() * 31L + Arrays.hashCode(entry.getValue().getRawData());
        }
        TreeMap<String, String> entities = new TreeMap<>();
        for (BlockPos place : chunk.getBlockEntitiesPos()) {
            CompoundTag tag = Game.saved(level, chunk, place);
            entities.put(place.toShortString(), String.valueOf(tag));
        }
        TreeMap<String, String> starts = new TreeMap<>();
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(level);
        chunk.getAllStarts().forEach((structure, start) -> {
            String text = start.createTag(context, pos).toString();
            starts.put(Game.name(level, structure), text);
        });
        TreeMap<String, String> references = new TreeMap<>();
        chunk.getAllReferences().forEach((structure, set) -> references.put(
                Game.name(level, structure), Arrays.toString(set.toLongArray())));
        long waiting = 7;
        for (var list : chunk.getPostProcessing()) {
            short[] sorted = list == null ? new short[0] : list.toShortArray();
            Arrays.sort(sorted);
            waiting = waiting * 1099511628211L + Arrays.hashCode(sorted);
        }
        out.writeInt(Game.x(pos));
        out.writeInt(Game.z(pos));
        out.writeInt(blocks.length / 2);
        out.write(blocks);
        out.writeLong(biomes);
        out.writeLong(heights);
        out.writeLong(light);
        text(out, entities.toString());
        text(out, starts.toString());
        text(out, references.toString());
        out.writeLong(waiting);
    }

    private static void text(DataOutputStream out, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }
}
