package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.SplashRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.RenderedTextBridge;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Keeps the yellow line on the title screen as it is.
 *
 * <p>The game shows these jokes and allusions in English in every language, and they mean nothing in
 * a literal translation. The line is measured and drawn within the same method.
 */
@Mixin(value = SplashRenderer.class, remap = false)
abstract class SplashRendererMixin {
    private static final AtomicBoolean universalTranslator$splashSurface = new AtomicBoolean();

    @Inject(method = "extractRenderState", at = @At("HEAD"), require = 0)
    private void universalTranslator$pushSplash(CallbackInfo callback) {
        RenderedTextBridge.surface("splash-26.x", universalTranslator$splashSurface);
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"), require = 0)
    private void universalTranslator$popSplash(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }
}
