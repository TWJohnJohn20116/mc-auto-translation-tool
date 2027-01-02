package org.universaltranslator.fabric;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Shows a folder in the file manager of the system, for which the game has no call before Minecraft 1.9. */
final class FolderOpener {
    private FolderOpener() {
    }

    static void open(Path directory) {
        String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String program = system.contains("win") && !system.contains("darwin") ? "explorer.exe"
                : system.contains("mac") || system.contains("darwin") ? "open" : "xdg-open";
        try {
            new ProcessBuilder(program, directory.toAbsolutePath().toString()).start();
        } catch (IOException failure) {
            GameLog.error("Could not open " + directory.getFileName(), failure);
        }
    }
}
