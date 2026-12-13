package dev.randomchunk.core;

/** What the chunk pass does with an original block. */
public final class BlockKind {
    public static final byte AIR = 0;
    /** Full solid blocks: they become the chunk material. */
    public static final byte REPLACE = 1;
    /** Water, and the plants that live in it. */
    public static final byte FLUID = 2;
    /** Portal frames, spawners, vaults and other blocks the game needs. */
    public static final byte KEEP = 3;
    public static final byte BEDROCK = 4;
    /** Chests and other loot holders; kept unless the configuration says otherwise. */
    public static final byte CONTAINER = 5;
    public static final byte LAVA = 6;
    /** Stairs, doors, beds, rails, workstations and other blocks that are not full cubes. */
    public static final byte SHAPED = 7;
    /** Grass, flowers, leaves and other plants of the generated terrain. */
    public static final byte PLANT = 8;

    private BlockKind() {
    }
}
