package dev.randomchunk.core;

/** What the chunk pass does with an original block. */
public final class BlockKind {
    public static final byte AIR = 0;
    /** Ordinary terrain: becomes the chunk material. */
    public static final byte REPLACE = 1;
    /** Water or lava that vanilla generated. */
    public static final byte FLUID = 2;
    /** Portal frames, spawners, vaults and other blocks the game needs. */
    public static final byte KEEP = 3;
    public static final byte BEDROCK = 4;
    /** Chests and other loot holders; kept unless the configuration says otherwise. */
    public static final byte CONTAINER = 5;

    private BlockKind() {
    }
}
