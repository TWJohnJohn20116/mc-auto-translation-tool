package org.universaltranslator.fabric;

import com.mojang.blaze3d.Blaze3D;

import java.nio.file.Path;

/** Shows a folder in the file manager of the system. Before Minecraft 26.3 this was part of {@code Util}. */
final class FolderOpener {
    private FolderOpener() {
    }

    static void open(Path directory) {
        Blaze3D.openPath(directory);
    }
}
