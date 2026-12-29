package org.universaltranslator.fabric.mixin;

import net.neoforged.neoforge.client.gui.overlay.ExtendedGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags titles and the action bar, which the loader draws in its own class in these versions.
 *
 * <p>Neither the class nor the methods are the game's, so there is nothing to remap.
 */
@Mixin(value = ExtendedGui.class, remap = false)
abstract class LoaderHudMixin {
    @Inject(method = "renderTitle", at = @At("HEAD"))
    private void universalTranslator$enterTitle(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    @Inject(method = "renderTitle", at = @At("RETURN"))
    private void universalTranslator$leaveTitle(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = "renderRecordOverlay", at = @At("HEAD"))
    private void universalTranslator$enterActionBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(method = "renderRecordOverlay", at = @At("RETURN"))
    private void universalTranslator$leaveActionBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
