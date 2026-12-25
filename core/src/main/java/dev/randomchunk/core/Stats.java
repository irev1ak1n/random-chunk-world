package dev.randomchunk.core;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

/** Counters for the status commands; safe to update from chunk workers. */
public final class Stats {
    private final AtomicLong chunks = new AtomicLong();
    private final AtomicLong blocks = new AtomicLong();
    private final AtomicLong nanos = new AtomicLong();
    private final AtomicLong skipped = new AtomicLong();
    private final AtomicLong failures = new AtomicLong();
    private final AtomicLong fluidTicks = new AtomicLong();
    private final AtomicLong protectedBlocks = new AtomicLong();
    private final AtomicLong movedByAdjacency = new AtomicLong();
    private final AtomicLong movedByNaturalLava = new AtomicLong();
    private final AtomicLong movedByVillage = new AtomicLong();
    private final AtomicLongArray byCategory = new AtomicLongArray(Category.values().length);
    private final AtomicLongArray rejected = new AtomicLongArray(Category.values().length);

    public void record(Category category, ChunkPass.Result result, long elapsedNanos) {
        chunks.incrementAndGet();
        blocks.addAndGet(result.replaced());
        nanos.addAndGet(elapsedNanos);
        fluidTicks.addAndGet(result.fluidTicks());
        protectedBlocks.addAndGet(result.protectedBlocks());
        byCategory.incrementAndGet(category.ordinal());
    }

    /** A hazardous candidate that was swapped for a safe material, by the category it had drawn. */
    public void recordRejected(Category drawn, boolean naturalLava) {
        rejected.incrementAndGet(drawn.ordinal());
        (naturalLava ? movedByNaturalLava : movedByAdjacency).incrementAndGet();
    }

    /** A village chunk that drew powder snow, lava or void and was given a safe material. */
    public void recordVillage(Category drawn) {
        rejected.incrementAndGet(drawn.ordinal());
        movedByVillage.incrementAndGet();
    }

    public void recordSkipped() {
        skipped.incrementAndGet();
    }

    public void recordFailure() {
        failures.incrementAndGet();
    }

    public record Snapshot(long chunks, long blocks, long nanos, long skipped, long failures, long fluidTicks,
                           long protectedBlocks, long movedByAdjacency, long movedByNaturalLava, long movedByVillage,
                           long[] byCategory, long[] rejected) {
        public double averageMicros() {
            return chunks == 0 ? 0 : nanos / 1000.0 / chunks;
        }
    }

    public Snapshot snapshot() {
        long[] counts = new long[Category.values().length];
        long[] moved = new long[counts.length];
        for (int i = 0; i < counts.length; i++) {
            counts[i] = byCategory.get(i);
            moved[i] = rejected.get(i);
        }
        return new Snapshot(chunks.get(), blocks.get(), nanos.get(), skipped.get(), failures.get(),
                fluidTicks.get(), protectedBlocks.get(), movedByAdjacency.get(), movedByNaturalLava.get(), movedByVillage.get(),
                counts, moved);
    }
}
