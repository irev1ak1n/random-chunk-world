package dev.randomchunk.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Starting weight ranges per category. Initial values, checked by sampling and not yet by play testing. */
public enum Preset {
    // Ordinary materials stay well ahead of the special ones in every region.
    CLASSIC("classic",
            r(10, 100), r(10, 100), r(10, 100), r(10, 60), r(10, 40),
            r(0, 0), r(2, 6), r(5, 10), r(5, 10), r(5, 10), r(5, 10), r(5, 10)),
    BALANCED("balanced",
            r(10, 100), r(10, 100), r(10, 100), r(10, 60), r(10, 40),
            r(0, 0), r(1, 3), r(2, 5), r(2, 5), r(2, 5), r(2, 5), r(2, 5)),
    EXTREME("extreme",
            r(10, 60), r(10, 60), r(10, 60), r(10, 40), r(10, 30),
            r(0, 0), r(10, 20), r(10, 25), r(15, 40), r(15, 40), r(15, 40), r(15, 40)),
    // Custom starts from the classic ranges; the configuration then overrides what it lists.
    CUSTOM("custom",
            r(10, 100), r(10, 100), r(10, 100), r(10, 60), r(10, 40),
            r(0, 0), r(2, 6), r(5, 10), r(5, 10), r(5, 10), r(5, 10), r(5, 10));

    private final String key;
    private final WeightRange[] ranges;

    Preset(String key, WeightRange... ranges) {
        if (ranges.length != Category.values().length) {
            throw new IllegalStateException("preset " + key + " must list every category");
        }
        this.key = key;
        this.ranges = ranges;
    }

    private static WeightRange r(double min, double max) {
        return new WeightRange(min, max);
    }

    public String key() {
        return key;
    }

    public Map<Category, WeightRange> ranges() {
        Map<Category, WeightRange> map = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            map.put(category, ranges[category.ordinal()]);
        }
        return map;
    }

    public static Optional<Preset> byKey(String key) {
        for (Preset preset : values()) {
            if (preset.key.equalsIgnoreCase(key)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }
}
