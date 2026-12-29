package org.universaltranslator.fabric;

import net.minecraft.resources.ResourceLocation;

/** Names a file of the game or of a mod. Minecraft 1.21 made the constructor private. */
final class GameIds {
    private GameIds() {
    }

    static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
