package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/** Tags the lines at the side of the screen with their {@code TextKind}. */
@Mixin(Gui.class)
abstract class ScoreboardHudContextMixin {
    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"))
    private void universalTranslator$enterScoreboard(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
    private void universalTranslator$leaveScoreboard(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
