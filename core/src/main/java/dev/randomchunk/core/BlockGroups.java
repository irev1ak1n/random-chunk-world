package dev.randomchunk.core;

import java.util.List;
import java.util.Set;

/** Named sets of blocks for the filter lists and the menus, decided from the block id and its category alone. */
public final class BlockGroups {
    /** Groups that are not engine categories, in the order the menus show them. */
    public static final List<String> NAMES = List.of("ores", "stone", "wood", "leaves", "glass", "wool_concrete",
            "animated", "performance");

    private static final Set<String> ANIMATED = Set.of("magma_block", "sea_lantern", "prismarine", "sculk",
            "respawn_anchor", "crying_obsidian");

    private BlockGroups() {
    }

    public static boolean isGroup(String name) {
        return NAMES.contains(name);
    }

    /** True if the name is a category or a group, so {@code category:name} is a valid selector. */
    public static boolean isKnown(String name) {
        return isGroup(name) || Category.byKey(name).isPresent();
    }

    public static boolean contains(String group, String id, Category category) {
        String path = id.substring(id.indexOf(':') + 1);
        return switch (group) {
            case "ores" -> path.endsWith("_ore") || path.equals("ancient_debris");
            case "stone" -> category == Category.COMMON;
            case "wood" -> path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_planks")
                    || path.endsWith("_stem") || path.endsWith("_hyphae") || path.contains("bamboo_block")
                    || path.equals("bamboo_mosaic");
            case "leaves" -> path.endsWith("_leaves");
            case "glass" -> path.contains("glass") || path.equals("slime_block") || path.equals("honey_block");
            case "wool_concrete" -> path.endsWith("_wool") || path.endsWith("_concrete");
            case "animated" -> ANIMATED.contains(path);
            case "performance" -> contains("leaves", id, category) || contains("glass", id, category)
                    || contains("animated", id, category);
            default -> false;
        };
    }

    /**
     * Whether a selector names this material. A selector is an id, {@code category:x} (an engine category or a group)
     * or {@code group:x}. Tags are the caller's business.
     */
    public static boolean matches(String selector, String id, Category category) {
        if (selector.startsWith("category:") || selector.startsWith("group:")) {
            String name = selector.substring(selector.indexOf(':') + 1);
            if (Category.byKey(name).isPresent()) {
                return category.key().equals(name);
            }
            return contains(name, id, category);
        }
        return selector.equals(id);
    }
}
