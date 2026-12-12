package dev.randomchunk.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Starting category weights. Initial values, tuned by reasoning only, not by play testing. */
public enum Preset {
    CLASSIC("classic", 30, 14, 28, 7, 4, 3, 5, 3, 4, 2),
    BALANCED("balanced", 32, 28, 22, 6, 3, 1, 3, 1, 3, 1),
    EXTREME("extreme", 12, 6, 14, 4, 14, 8, 12, 12, 10, 8),
    // Custom starts from the classic weights; the configuration then overrides what it lists.
    CUSTOM("custom", 30, 14, 28, 7, 4, 3, 5, 3, 4, 2);

    private final String key;
    private final double[] weights;

    Preset(String key, double... weights) {
        this.key = key;
        this.weights = weights;
    }

    public String key() {
        return key;
    }

    public Map<Category, Double> weights() {
        Map<Category, Double> map = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            map.put(category, weights[category.ordinal()]);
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
