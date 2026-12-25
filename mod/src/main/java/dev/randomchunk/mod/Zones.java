package dev.randomchunk.mod;

import dev.randomchunk.core.Box;
import dev.randomchunk.core.ChunkPass;
import dev.randomchunk.core.Pillar;
import dev.randomchunk.core.StructureMode;
import dev.randomchunk.core.config.ModConfig;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Places where vanilla geometry must survive: portal rooms, the blaze spawner room, End towers. */
public final class Zones {
    private static final String END = "minecraft:the_end";
    private static final Set<String> STRUCTURES = Set.of("minecraft:stronghold", "minecraft:fortress");
    // The stronghold portal room and the nether fortress monster throne.
    private static final Set<String> PIECES = Set.of("minecraft:shpr", "minecraft:nemt");

    private Zones() {
    }

    public interface StartChunks {
        ChunkAccess get(int chunkX, int chunkZ);
    }

    record Found(List<ChunkPass.Zone> zones, List<Pillar> pillars, boolean village) {
    }

    static Found find(ServerLevel level, ChunkAccess chunk, ModConfig config, StartChunks starts) {
        List<ChunkPass.Zone> zones = new ArrayList<>();
        List<Pillar> pillars = new ArrayList<>();
        int chunkX = PosCompat.x(chunk.getPos());
        int chunkZ = PosCompat.z(chunk.getPos());
        boolean village = structureZones(level, chunk, chunkX, chunkZ, starts, zones, config);
        if (config.endTowers() && Compat.dimensionId(level).equals(END)) {
            for (SpikeCompat.Spike spike : SpikeCompat.spikes(level)) {
                Pillar pillar = spike.pillar();
                if (!pillar.intersectsChunk(chunkX, chunkZ)) {
                    continue;
                }
                pillars.add(pillar);
                // Bedrock under the crystal and the iron cage around it.
                int top = spike.height();
                zones.add(new ChunkPass.Zone(new Box(pillar.centerX() - 2, top, pillar.centerZ() - 2,
                        pillar.centerX() + 2, top + 3, pillar.centerZ() + 2), ChunkPass.ZoneMode.ALWAYS));
            }
        }
        return new Found(zones, pillars, village);
    }

    // One box per structure piece, so a village is protected house by house and not as one huge block.
    private static boolean structureZones(ServerLevel level, ChunkAccess chunk, int chunkX, int chunkZ,
                                       StartChunks starts, List<ChunkPass.Zone> zones, ModConfig config) {
        if (chunk.getAllReferences().isEmpty()) {
            return false;
        }
        boolean village = false;
        Registry<Structure> registry = ChunkCompat.structures(level.registryAccess());
        for (Map.Entry<Structure, LongSet> reference : chunk.getAllReferences().entrySet()) {
            var key = registry.getKey(reference.getKey());
            if (key == null) {
                continue;
            }
            String id = key.toString();
            village |= id.startsWith("minecraft:village");
            boolean rooms = config.progression() && STRUCTURES.contains(id);
            StructureMode mode = config.structureModeFor(id);
            if (mode == StructureMode.FUNCTIONAL && !config.keepFunctionalBlocks()) {
                mode = StructureMode.FULL;
            }
            if (!rooms && mode == StructureMode.FULL) {
                continue;
            }
            ChunkPass.ZoneMode pieceMode = mode == StructureMode.VANILLA ? ChunkPass.ZoneMode.VANILLA
                    : ChunkPass.ZoneMode.FUNCTIONAL;
            for (long packed : reference.getValue()) {
                ChunkAccess origin = starts.get(ChunkPos.getX(packed), ChunkPos.getZ(packed));
                if (origin == null) {
                    throw new IllegalStateException("structure start chunk is not available");
                }
                StructureStart start = origin.getStartForStructure(reference.getKey());
                if (!UpgradeCompat.isUsable(start)) {
                    continue;
                }
                for (StructurePiece piece : start.getPieces()) {
                    BoundingBox box = piece.getBoundingBox();
                    Box converted = new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    if (!converted.intersectsChunk(chunkX, chunkZ)) {
                        continue;
                    }
                    var type = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
                    if (rooms && type != null && PIECES.contains(type.toString())) {
                        zones.add(new ChunkPass.Zone(converted, ChunkPass.ZoneMode.ROOM));
                    }
                    if (mode != StructureMode.FULL) {
                        zones.add(new ChunkPass.Zone(converted, pieceMode));
                    }
                }
            }
        }
        return village;
    }
}
