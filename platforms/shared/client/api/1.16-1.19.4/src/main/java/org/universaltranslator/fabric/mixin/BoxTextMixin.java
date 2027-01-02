package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.BoxInk;

/** Has the text boxes of the settings draw without a shadow and in the colour of the panel; see {@link BoxInk}. */
@Mixin(Font.class)
abstract class BoxTextMixin {
    @ModifyVariable(
            method = {
                    "drawInternal(Ljava/lang/String;FFILcom/mojang/math/Matrix4f;ZZ)I",
                    "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFILcom/mojang/math/Matrix4f;Z)I"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean universalTranslator$dropShadow(boolean shadow) {
        return BoxInk.shadow(shadow);
    }

    @ModifyVariable(
            method = {
                    "drawInternal(Ljava/lang/String;FFILcom/mojang/math/Matrix4f;ZZ)I",
                    "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFILcom/mojang/math/Matrix4f;Z)I"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int universalTranslator$inkText(int color) {
        return BoxInk.text(color);
    }
}
