package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the player list with its {@code TextKind}.
 *
 * <p>Targets {@code Hud} from 26.2 on, where the HUD moved to from {@code Gui}.
 */
@Mixin(Hud.class)
abstract class PlayerListHudContextMixin {
    @Inject(method = "extractTabList", at = @At("HEAD"))
    private void universalTranslator$enterPlayerList(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
    }

    @Inject(method = "extractTabList", at = @At("RETURN"))
    private void universalTranslator$leavePlayerList(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
