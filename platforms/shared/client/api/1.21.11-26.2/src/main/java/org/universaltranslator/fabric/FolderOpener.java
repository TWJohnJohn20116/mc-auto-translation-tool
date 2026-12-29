package org.universaltranslator.fabric;

import net.minecraft.util.Util;

import java.nio.file.Path;

/** Shows a folder in the file manager of the system. Minecraft 26.3 moved this to {@code Blaze3D}. */
final class FolderOpener {
    private FolderOpener() {
    }

    static void open(Path directory) {
        Util.getPlatform().openPath(directory);
    }
}
