package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ComponentRenderUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Keeps the game from translating the pieces it measures while it wraps a text.
 *
 * <p>Before Minecraft 1.16 it measures them with the method that also measures whole lines.
 */
@Mixin(ComponentRenderUtils.class)
abstract class WrappedMeasureMixin {
    @Inject(method = "wrapComponents", at = @At("HEAD"))
    private static void universalTranslator$beginWrapping(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "wrapComponents", at = @At("RETURN"))
    private static void universalTranslator$endWrapping(CallbackInfoReturnable<?> callback) {
        TranslationRenderContext.popTextInput();
    }
}
