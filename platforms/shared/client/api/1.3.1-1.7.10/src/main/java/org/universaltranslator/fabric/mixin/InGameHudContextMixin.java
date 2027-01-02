package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the regions of the HUD with the {@code TextKind} they draw.
 *
 * <p>Up to Minecraft 1.7.10 one method draws them all, and the sections it reports to the profiler tell them apart.
 */
@Mixin(Gui.class)
abstract class InGameHudContextMixin {
    /** The list of the players is the last thing in the method, and its section is never closed. */
    @Unique
    private boolean universalTranslator$inPlayerList;

    @Inject(
            method = "render",
            at = @At(value = "INVOKE_STRING", args = "ldc=overlayMessage",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V"))
    private void universalTranslator$enterActionBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V"),
            slice = @Slice(from = @At(value = "INVOKE_STRING", args = "ldc=overlayMessage",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V")))
    private void universalTranslator$leaveActionBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE_STRING", args = "ldc=playerList",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V"))
    private void universalTranslator$enterPlayerList(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
        universalTranslator$inPlayerList = true;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalTranslator$leavePlayerList(CallbackInfo callback) {
        if (universalTranslator$inPlayerList) {
            universalTranslator$inPlayerList = false;
            TranslationRenderContext.pop();
        }
    }
}
