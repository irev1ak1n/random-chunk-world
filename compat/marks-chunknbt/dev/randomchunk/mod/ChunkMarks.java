package dev.randomchunk.mod;

import net.minecraft.world.level.chunk.ChunkAccess;

// Fabric API for this version has no chunk attachments, so the mark lives in a mixin field saved in the chunk tag.
final class ChunkMarks {
    static final String TAG = "randomchunkworld_processed";

    private ChunkMarks() {
    }

    static void init() {
    }

    static String get(ChunkAccess chunk) {
        return ((MarkHolder) chunk).randomchunk$getMark();
    }

    static void set(ChunkAccess chunk, String fingerprint) {
        ((MarkHolder) chunk).randomchunk$setMark(fingerprint);
    }
}
