package dev.randomchunk.core;

import java.util.Optional;

/** Groups of chunk materials; each group has one weight in the configuration. */
public enum Category {
    COMMON("common"),
    RESOURCE("resources"),
    DECORATIVE("decorative"),
    VALUABLE("valuable"),
    GRAVITY("gravity"),
    HAZARDOUS("hazardous"),
    WATER("water"),
    LAVA("lava"),
    VOID("void"),
    TNT("tnt");

    private final String key;

    Category(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    /** Chunks of these categories are always a solid, harmless block. */
    public boolean isPlainSolid() {
        return this == COMMON || this == RESOURCE || this == DECORATIVE || this == VALUABLE;
    }

    /** The chunk keeps no solid terrain, so structure supports must be preserved explicitly. */
    public boolean removesSupport() {
        return this == WATER || this == LAVA || this == VOID;
    }

    public boolean isFluid() {
        return this == WATER || this == LAVA;
    }

    public static Optional<Category> byKey(String key) {
        for (Category category : values()) {
            if (category.key.equals(key)) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }
}
