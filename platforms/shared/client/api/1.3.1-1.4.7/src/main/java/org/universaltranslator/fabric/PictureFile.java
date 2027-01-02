package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

/** Has the next rectangles show a picture. Up to Minecraft 1.4.7 it is loaded and chosen in two steps. */
final class PictureFile {
    private PictureFile() {
    }

    static void bind(ResourceLocation picture) {
        TextureManager pictures = Minecraft.getInstance().textureManager;
        pictures.bind(pictures.load(picture.file()));
    }
}
