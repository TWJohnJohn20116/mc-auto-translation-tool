package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Has the next rectangles show a picture. */
final class PictureFile {
    private PictureFile() {
    }

    static void bind(ResourceLocation picture) {
        Minecraft.getInstance().textureManager.bind(picture.file());
    }
}
