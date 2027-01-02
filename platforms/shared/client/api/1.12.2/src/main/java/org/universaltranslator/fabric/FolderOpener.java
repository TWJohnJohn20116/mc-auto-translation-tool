package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.GLX;

import java.nio.file.Path;

/** Shows a folder in the file manager of the system. Minecraft 1.13 moved the call to {@code Util}. */
final class FolderOpener {
    private FolderOpener() {
    }

    static void open(Path directory) {
        GLX.openFile(directory.toFile());
    }
}
