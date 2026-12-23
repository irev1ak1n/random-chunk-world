package dev.randomchunk.core;

import java.util.Optional;

public enum FluidMode {
    /** Natural, unless a mode is chosen. */
    AUTO("auto"),
    /** Every exposed generated fluid block is allowed to start flowing. */
    NATURAL("natural"),
    /** Only a limited number of fluid blocks per chunk start flowing. */
    CONTROLLED("controlled"),
    /** Generated fluids stay put until something disturbs them. */
    CONTAINED("contained");

    private final String key;

    FluidMode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<FluidMode> byKey(String key) {
        for (FluidMode mode : values()) {
            if (mode.key.equalsIgnoreCase(key)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
