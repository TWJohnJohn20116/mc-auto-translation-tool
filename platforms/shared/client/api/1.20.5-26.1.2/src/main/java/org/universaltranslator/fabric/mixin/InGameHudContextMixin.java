package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the regions of the HUD with the {@code TextKind} they draw.
 *
 * <p>Minecraft 26.1 renamed these methods from {@code render*} to {@code extract*}, and both names are given.
 */
@Mixin(Gui.class)
abstract class InGameHudContextMixin {
    @Inject(method = {"renderChat", "extractChat"}, at = @At("HEAD"))
    private void universalTranslator$enterChat(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.CHAT);
    }

    @Inject(method = {"renderChat", "extractChat"}, at = @At("RETURN"))
    private void universalTranslator$leaveChat(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = {"renderScoreboardSidebar", "extractScoreboardSidebar"}, at = @At("HEAD"))
    private void universalTranslator$enterScoreboard(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    @Inject(method = {"renderScoreboardSidebar", "extractScoreboardSidebar"}, at = @At("RETURN"))
    private void universalTranslator$leaveScoreboard(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = {"renderTitle", "extractTitle"}, at = @At("HEAD"))
    private void universalTranslator$enterTitle(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    @Inject(method = {"renderTitle", "extractTitle"}, at = @At("RETURN"))
    private void universalTranslator$leaveTitle(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = {"renderOverlayMessage", "extractOverlayMessage"}, at = @At("HEAD"))
    private void universalTranslator$enterActionBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(method = {"renderOverlayMessage", "extractOverlayMessage"}, at = @At("RETURN"))
    private void universalTranslator$leaveActionBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
