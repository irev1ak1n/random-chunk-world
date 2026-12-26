package rcwtest;

import net.minecraft.resources.ResourceLocation;

final class Ids {
    static ResourceLocation of(String name) {
        return ResourceLocation.fromNamespaceAndPath("rcwtest", name);
    }
}
