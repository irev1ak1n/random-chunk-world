package dev.randomchunk.core;

import java.util.Optional;

/** How naturally generated structures are treated. */
public enum StructureMode {
    /** Ordinary building blocks are randomized; doors, beds, workstations, rails and the like stay. */
    FUNCTIONAL("functional"),
    /** Structures are left exactly as vanilla generated them; only the terrain around them is randomized. */
    VANILLA("vanilla"),
    /** Structures are randomized like terrain; only the progression blocks stay. */
    FULL("full");

    private final String key;

    StructureMode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<StructureMode> byKey(String key) {
        for (StructureMode mode : values()) {
            if (mode.key.equalsIgnoreCase(key)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
