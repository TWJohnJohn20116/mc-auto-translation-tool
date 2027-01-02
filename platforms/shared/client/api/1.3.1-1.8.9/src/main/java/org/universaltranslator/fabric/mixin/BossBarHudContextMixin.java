package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Tags the one boss bar with its {@code TextKind}, which the HUD draws itself up to Minecraft 1.8.9. */
@Mixin(Gui.class)
abstract class BossBarHudContextMixin {
    @Inject(method = "renderBossBars", at = @At("HEAD"))
    private void universalTranslator$enterBossBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.BOSS_BAR);
    }

    @Inject(method = "renderBossBars", at = @At("RETURN"))
    private void universalTranslator$leaveBossBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
