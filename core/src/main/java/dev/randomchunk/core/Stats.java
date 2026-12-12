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
    private final AtomicLongArray byCategory = new AtomicLongArray(Category.values().length);

    public void record(Category category, ChunkPass.Result result, long elapsedNanos) {
        chunks.incrementAndGet();
        blocks.addAndGet(result.replaced());
        nanos.addAndGet(elapsedNanos);
        fluidTicks.addAndGet(result.fluidTicks());
        byCategory.incrementAndGet(category.ordinal());
    }

    public void recordSkipped() {
        skipped.incrementAndGet();
    }

    public void recordFailure() {
        failures.incrementAndGet();
    }

    public record Snapshot(long chunks, long blocks, long nanos, long skipped, long failures, long fluidTicks,
                           long[] byCategory) {
        public double averageMicros() {
            return chunks == 0 ? 0 : nanos / 1000.0 / chunks;
        }
    }

    public Snapshot snapshot() {
        long[] counts = new long[Category.values().length];
        for (int i = 0; i < counts.length; i++) {
            counts[i] = byCategory.get(i);
        }
        return new Snapshot(chunks.get(), blocks.get(), nanos.get(), skipped.get(), failures.get(),
                fluidTicks.get(), counts);
    }
}
