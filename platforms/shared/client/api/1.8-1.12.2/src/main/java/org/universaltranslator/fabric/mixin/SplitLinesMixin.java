package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.ColoredText;

/** Captures the lines of a text the font wraps itself, which it draws before Minecraft 1.13 without the method for all others. */
@Mixin(Font.class)
abstract class SplitLinesMixin {
    @ModifyVariable(method = "drawAligned(Ljava/lang/String;IIIIZ)I", at = @At("HEAD"), argsOnly = true)
    private String universalTranslator$translateLine(String text) {
        return ColoredText.translate(text);
    }
}
