package org.universaltranslator.fabric;

import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;

/** Where a file of a resource pack comes from and what is in it. Up to Minecraft 1.18.2 the game calls its own pack "Default". */
final class GameResources {
    private GameResources() {
    }

    /** Whether it is from the game itself and not from a pack on top of it. */
    static boolean isOfTheGame(Resource resource) {
        return "Default".equals(resource.getSourceName()) || "vanilla".equals(resource.getSourceName());
    }

    static InputStream open(Resource resource) throws IOException {
        return resource.getInputStream();
    }
}
