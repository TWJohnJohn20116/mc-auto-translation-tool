package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags everything the player list draws as {@code PLAYER_LIST_HEADER}.
 *
 * <p>The list is asked itself, because the HUD method around it differs between versions and loaders.
 * Minecraft 26.1 renamed the method, and both names are given.
 */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerListHudContextMixin {
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void universalTranslator$enterPlayerList(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
    }

    @Inject(method = {"render", "extractRenderState"}, at = @At("RETURN"))
    private void universalTranslator$leavePlayerList(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
