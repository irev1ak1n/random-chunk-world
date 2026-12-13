package dev.randomchunk.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * Which category pairs may not sit close together. A rule is a distance: two chunks of the pair must be at
 * least that many chunks apart, so 2 leaves one chunk between them and 1 means no restriction.
 */
public final class Adjacency {
    private final boolean enabled;
    private final boolean diagonal;
    private final int[][] required;
    private final int reach;

    private Adjacency(boolean enabled, boolean diagonal, int[][] required) {
        this.enabled = enabled;
        this.diagonal = diagonal;
        this.required = required;
        int max = 1;
        for (int[] row : required) {
            for (int distance : row) {
                max = Math.max(max, distance);
            }
        }
        this.reach = max;
    }

    /** The rules that follow from how the blocks behave: fire and explosions, and fluid meeting open air. */
    public static Map<String, Integer> defaultRules() {
        Map<String, Integer> rules = new java.util.LinkedHashMap<>();
        rules.put("tnt-tnt", 2);
        rules.put("tnt-lava", 2);
        rules.put("tnt-infested", 2);
        rules.put("water-lava", 2);
        rules.put("infested-infested", 2);
        rules.put("water-void", 2);
        rules.put("lava-void", 2);
        return rules;
    }

    public static Adjacency none() {
        return new Adjacency(false, true, new int[Category.values().length][Category.values().length]);
    }

    /** Rule names are two category keys joined by a dash; a distance below 2 switches the rule off. */
    public static Adjacency of(boolean enabled, boolean diagonal, Map<String, Integer> rules) {
        int size = Category.values().length;
        int[][] required = new int[size][size];
        for (Map.Entry<String, Integer> rule : rules.entrySet()) {
            Category[] pair = parse(rule.getKey());
            if (pair == null) {
                throw new IllegalArgumentException("adjacency rule " + rule.getKey() + " must look like tnt-lava");
            }
            required[pair[0].ordinal()][pair[1].ordinal()] = rule.getValue();
            required[pair[1].ordinal()][pair[0].ordinal()] = rule.getValue();
        }
        return new Adjacency(enabled, diagonal, required);
    }

    public static Category[] parse(String name) {
        String[] parts = name.split("-");
        if (parts.length != 2) {
            return null;
        }
        Category a = Category.byKey(parts[0]).orElse(null);
        Category b = Category.byKey(parts[1]).orElse(null);
        return a == null || b == null ? null : new Category[]{a, b};
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean diagonal() {
        return diagonal;
    }

    /** How far apart two chunks of these categories must be; 1 or less for no restriction. */
    public int required(Category a, Category b) {
        return required[a.ordinal()][b.ordinal()];
    }

    /** True if this category takes part in any rule. */
    public boolean restricts(Category category) {
        if (!enabled) {
            return false;
        }
        for (int distance : required[category.ordinal()]) {
            if (distance > 1) {
                return true;
            }
        }
        return false;
    }

    /** The largest distance of any rule; no chunk further away than this can matter. */
    public int reach() {
        return reach;
    }

    /** Two chunks conflict when they are closer than the pair requires. */
    public boolean conflicts(Category a, Category b, int dx, int dz) {
        int need = required[a.ordinal()][b.ordinal()];
        if (need <= 1) {
            return false;
        }
        int distance = diagonal ? Math.max(Math.abs(dx), Math.abs(dz)) : Math.abs(dx) + Math.abs(dz);
        return distance < need;
    }
}
