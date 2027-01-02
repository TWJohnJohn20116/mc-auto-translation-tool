package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.ColoredText;

/** Captures everything the game draws, on the screen as well as in the world. */
@Mixin(Font.class)
abstract class TextRendererMixin {
    /** Draws the text or its shadow. Lines the font wraps itself come through here as well. */
    @ModifyVariable(method = "drawLayer(Ljava/lang/String;IIIZ)I", at = @At("HEAD"), argsOnly = true)
    private String universalTranslator$translatePreparedString(String text) {
        return ColoredText.translate(text);
    }
}
