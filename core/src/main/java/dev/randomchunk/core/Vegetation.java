package dev.randomchunk.core;

import java.util.Optional;

/** What happens to grass, flowers, vines and other plants of the generated terrain. */
public enum Vegetation {
    /** Plants become chunk blocks like everything else. */
    REPLACE("replace"),
    /** Plants stay as vanilla generated them, standing on the new ground. */
    KEEP("keep"),
    /** Plants are removed, which leaves the plain ground surface. */
    REMOVE("remove");

    private final String key;

    Vegetation(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<Vegetation> byKey(String key) {
        for (Vegetation mode : values()) {
            if (mode.key.equalsIgnoreCase(key)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
