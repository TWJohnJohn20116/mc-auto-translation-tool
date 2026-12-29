package org.universaltranslator.fabric;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.List;

/** Finds the language files of the game. Minecraft 1.21.11 renamed the class that names a file. */
final class LanguageFiles {
    private LanguageFiles() {
    }

    /** The files for {@code code} of the game and of every resource pack, in the order they are applied. */
    static List<Resource> of(ResourceManager resources, String code) {
        return resources.getResourceStack(ResourceLocation.withDefaultNamespace("lang/" + code + ".json"));
    }
}
