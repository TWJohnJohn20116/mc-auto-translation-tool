package org.universaltranslator.forge.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.forge.TranslationRenderContext;

@Mixin(remap = false, value = Hud.class)
abstract class InGameHudContextMixin {
    @Inject(
            method = "extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$enterChat(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.CHAT);
    }

    @Inject(
            method = "extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$leaveChat(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(
            method = "extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$enterScoreboard(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    @Inject(
            method = "extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$leaveScoreboard(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.pop();
    }



    @Inject(
            method = "extractTitle(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$enterTitle(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    @Inject(
            method = "extractTitle(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$leaveTitle(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(
            method = "extractOverlayMessage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"))
    private void universalTranslator$enterActionBar(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(
            method = "extractOverlayMessage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("RETURN"))
    private void universalTranslator$leaveActionBar(
            GuiGraphicsExtractor graphics, CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
