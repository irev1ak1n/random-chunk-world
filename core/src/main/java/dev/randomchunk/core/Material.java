package dev.randomchunk.core;

/** One block a chunk can be made of. {@code index} is the block's registry number. */
public record Material(String id, Category category, int index) {
}
