package org.universaltranslator.fabric;

import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;

/** Where a file of a resource pack comes from and what is in it. */
final class GameResources {
    private GameResources() {
    }

    /** Whether it is from the game itself and not from a pack on top of it. */
    static boolean isOfTheGame(Resource resource) {
        return "vanilla".equals(resource.sourcePackId());
    }

    static InputStream open(Resource resource) throws IOException {
        return resource.open();
    }
}
