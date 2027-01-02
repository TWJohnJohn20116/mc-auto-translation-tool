package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.BoxInk;

/** Has the text boxes of the settings draw without a shadow and in the colour of the panel; see {@link BoxInk}. */
@Mixin(Font.class)
abstract class BoxTextMixin {
    @Inject(method = "drawLayer(Ljava/lang/String;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void universalTranslator$dropShadow(String text, int x, int y, int color, boolean shadow,
            CallbackInfoReturnable<Integer> callback) {
        if (shadow && !BoxInk.shadow(true)) {
            // Where the text ends; the text itself answers that, and the larger number counts.
            callback.setReturnValue(0);
        }
    }

    @ModifyVariable(
            method = "drawLayer(Ljava/lang/String;IIIZ)I",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int universalTranslator$inkText(int color) {
        return BoxInk.text(color);
    }
}
