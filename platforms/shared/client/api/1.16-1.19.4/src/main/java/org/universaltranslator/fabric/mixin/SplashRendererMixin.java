package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.RenderedTextBridge;

/**
 * Keeps the yellow line on the title screen as it is.
 *
 * <p>The game shows these jokes and allusions in English in every language, and they mean nothing in
 * a literal translation. Up to Minecraft 1.19.4 the title screen draws the line itself, among texts that
 * are translated, so the line is exempted by its content.
 */
@Mixin(TitleScreen.class)
abstract class SplashRendererMixin {
    @Shadow
    private String splash;

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$keepSplash(CallbackInfo callback) {
        RenderedTextBridge.keep(splash);
    }
}
