package org.universaltranslator.fabric;

/**
 * Stands in for the type of the same name from Minecraft 1.6.1 on, where the files of the game moved to other places.
 */
final class ResourceLocation {
    private final String file;

    ResourceLocation(String namespace, String path) {
        // The game smooths a picture only when it is asked to, and the logos are larger than they are shown.
        file = "minecraft".equals(namespace) ? before(path) : "%blur%/assets/" + namespace + "/" + path;
    }

    /** The name the game loads it by. */
    String file() {
        return file;
    }

    private static String before(String path) {
        switch (path) {
            case "textures/gui/widgets.png":
                return "/gui/gui.png";
            case "textures/gui/icons.png":
                return "/gui/icons.png";
            case "textures/gui/title/background/panorama_0.png":
                return "%blur%/title/bg/panorama0.png";
            default:
                throw new IllegalArgumentException("No place before Minecraft 1.6.1 is known for " + path);
        }
    }
}
