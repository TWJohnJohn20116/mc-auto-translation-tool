package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.GuiComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.BoxInk;

/** Has the text boxes of the settings draw their cursor in the colour of the panel; see {@link BoxInk}. */
@Mixin(GuiComponent.class)
abstract class BoxCursorMixin {
    @ModifyVariable(
            method = "fill(Lcom/mojang/blaze3d/vertex/PoseStack;IIIII)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private static int universalTranslator$inkCursor(int color) {
        return BoxInk.cursor(color);
    }
}
