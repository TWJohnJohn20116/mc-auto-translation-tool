package org.universaltranslator.fabric;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.List;

/** Finds the language files of the game. Up to Minecraft 1.21.10 the class that names a file has another name. */
final class LanguageFiles {
    private LanguageFiles() {
    }

    /** The files for {@code code} of the game and of every resource pack, in the order they are applied. */
    static List<Resource> of(ResourceManager resources, String code) {
        return resources.getResourceStack(Identifier.withDefaultNamespace(LanguageFormat.path(code)));
    }
}
