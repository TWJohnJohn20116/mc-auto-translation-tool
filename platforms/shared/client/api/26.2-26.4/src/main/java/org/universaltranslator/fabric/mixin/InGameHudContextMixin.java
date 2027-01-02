package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the regions of the HUD with the {@code TextKind} they draw.
 *
 * <p>Targets {@code Hud} from 26.2 on, where the HUD moved to from {@code Gui}.
 */
@Mixin(Hud.class)
abstract class InGameHudContextMixin {
    @Inject(method = "extractChat", at = @At("HEAD"))
    private void universalTranslator$enterChat(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.CHAT);
    }

    @Inject(method = "extractChat", at = @At("RETURN"))
    private void universalTranslator$leaveChat(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"))
    private void universalTranslator$enterScoreboard(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("RETURN"))
    private void universalTranslator$leaveScoreboard(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = "extractTitle", at = @At("HEAD"))
    private void universalTranslator$enterTitle(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    @Inject(method = "extractTitle", at = @At("RETURN"))
    private void universalTranslator$leaveTitle(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }

    @Inject(method = "extractOverlayMessage", at = @At("HEAD"))
    private void universalTranslator$enterActionBar(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    @Inject(method = "extractOverlayMessage", at = @At("RETURN"))
    private void universalTranslator$leaveActionBar(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
