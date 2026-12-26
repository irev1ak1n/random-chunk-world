package rcwtest;

import net.minecraft.resources.Identifier;

final class Ids {
    static Identifier of(String name) {
        return Identifier.fromNamespaceAndPath("rcwtest", name);
    }
}
