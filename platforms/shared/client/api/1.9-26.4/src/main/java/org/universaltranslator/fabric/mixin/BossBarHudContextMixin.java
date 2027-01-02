package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Tags the boss bars with their {@code TextKind}. Minecraft 26.1 renamed the method. */
@Mixin(BossHealthOverlay.class)
abstract class BossBarHudContextMixin {
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void universalTranslator$enterBossBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.BOSS_BAR);
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void universalTranslator$leaveBossBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
