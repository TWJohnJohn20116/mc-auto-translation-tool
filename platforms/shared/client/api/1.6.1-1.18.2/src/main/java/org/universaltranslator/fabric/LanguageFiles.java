package org.universaltranslator.fabric;

import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** Finds the language files of the game. Up to Minecraft 1.18.2 looking for a missing one fails. */
final class LanguageFiles {
    private LanguageFiles() {
    }

    /** The files for {@code code} of the game and of every resource pack, in the order they are applied. */
    static List<Resource> of(ResourceManager resources, String code) throws IOException {
        try {
            return existing(resources, code);
        } catch (FileNotFoundException missing) {
            return Collections.emptyList();
        }
    }

    /** Up to Minecraft 1.8.1 the game does not declare the exception, which could not be caught then. */
    private static List<Resource> existing(ResourceManager resources, String code) throws IOException {
        return resources.getResources(GameIds.of("minecraft", LanguageFormat.path(code)));
    }
}
