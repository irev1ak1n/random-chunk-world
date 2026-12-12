package dev.randomchunk.mod;

import dev.randomchunk.core.Box;
import dev.randomchunk.core.ChunkPass;
import dev.randomchunk.core.Pillar;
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

    record Found(List<ChunkPass.Zone> zones, List<Pillar> pillars) {
    }

    static Found find(ServerLevel level, ChunkAccess chunk, ModSwitches switches, StartChunks starts) {
        List<ChunkPass.Zone> zones = new ArrayList<>();
        List<Pillar> pillars = new ArrayList<>();
        int chunkX = PosCompat.x(chunk.getPos());
        int chunkZ = PosCompat.z(chunk.getPos());
        if (switches.progression()) {
            structureRooms(level, chunk, chunkX, chunkZ, starts, zones);
        }
        if (switches.endTowers() && Compat.dimensionId(level).equals(END)) {
            for (SpikeCompat.Spike spike : SpikeCompat.spikes(level)) {
                Pillar pillar = spike.pillar();
                if (!pillar.intersectsChunk(chunkX, chunkZ)) {
                    continue;
                }
                pillars.add(pillar);
                // Bedrock under the crystal and the iron cage around it.
                int top = spike.height();
                zones.add(new ChunkPass.Zone(new Box(pillar.centerX() - 2, top, pillar.centerZ() - 2,
                        pillar.centerX() + 2, top + 3, pillar.centerZ() + 2), true));
            }
        }
        return new Found(zones, pillars);
    }

    record ModSwitches(boolean progression, boolean endTowers) {
    }

    private static void structureRooms(ServerLevel level, ChunkAccess chunk, int chunkX, int chunkZ,
                                       StartChunks starts, List<ChunkPass.Zone> zones) {
        if (chunk.getAllReferences().isEmpty()) {
            return;
        }
        Registry<Structure> registry = ChunkCompat.structures(level.registryAccess());
        for (Map.Entry<Structure, LongSet> reference : chunk.getAllReferences().entrySet()) {
            var key = registry.getKey(reference.getKey());
            if (key == null || !STRUCTURES.contains(key.toString())) {
                continue;
            }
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
                    var type = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
                    if (type == null || !PIECES.contains(type.toString())) {
                        continue;
                    }
                    BoundingBox box = piece.getBoundingBox();
                    Box converted = new Box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    if (converted.intersectsChunk(chunkX, chunkZ)) {
                        zones.add(new ChunkPass.Zone(converted, false));
                    }
                }
            }
        }
    }
}
