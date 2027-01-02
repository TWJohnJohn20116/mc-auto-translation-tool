package org.universaltranslator.fabric;

import net.minecraft.Util;

import java.nio.file.Path;

/** Shows a folder in the file manager of the system. Minecraft 1.21.11 moved {@code Util}. */
final class FolderOpener {
    private FolderOpener() {
    }

    static void open(Path directory) {
        Util.getPlatform().openFile(directory.toFile());
    }
}
