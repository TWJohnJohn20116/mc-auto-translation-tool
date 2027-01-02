package org.universaltranslator.fabric;

import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;

/** Where a file of a resource pack comes from and what is in it. Up to Minecraft 1.7.10 nothing tells its pack. */
final class GameResources {
    private GameResources() {
    }

    /** False for every one: the first is the one of the game itself, and that is what the caller falls back to. */
    static boolean isOfTheGame(Resource resource) {
        return false;
    }

    static InputStream open(Resource resource) throws IOException {
        return resource.getInputStream();
    }
}
