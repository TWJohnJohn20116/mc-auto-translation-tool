package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the regions of the HUD with the {@code TextKind} they draw.
 *
 * <p>Up to Minecraft 1.20.4 one method draws titles and the action bar along with everything else, and the
 * sections it reports to the profiler tell them apart. Forge and NeoForge draw these two in a class of their
 * own, so there the four hooks on that method never run and {@code LoaderHudMixin} takes their place.
 * That is also why they are optional: a loader may change a method it does not call.
 */
@Mixin(Gui.class)
abstract class InGameHudContextMixin {
    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"))
    private void universalTranslator$enterScoreboard(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
    private void universalTranslator$leaveScoreboard(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", require = 0,
            at = @At(value = "INVOKE_STRING", args = "ldc=titleAndSubtitle",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V"))
    private void universalTranslator$enterTitle(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", require = 0,
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"),
            slice = @Slice(from = @At(value = "INVOKE_STRING", args = "ldc=titleAndSubtitle",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V")))
    private void universalTranslator$leaveTitle(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", require = 0,
            at = @At(value = "INVOKE_STRING", args = "ldc=overlayMessage",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V"))
    private void universalTranslator$enterActionBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", require = 0,
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"),
            slice = @Slice(from = @At(value = "INVOKE_STRING", args = "ldc=overlayMessage",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V")))
    private void universalTranslator$leaveActionBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
