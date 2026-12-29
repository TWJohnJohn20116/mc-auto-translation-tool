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
 * <p>Minecraft 26.4 dropped {@code Hud.extractTabList}; the list draws itself.
 */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerListHudContextMixin {
    // Named in full: the class may declare more than one method of this name.
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"))
    private void universalTranslator$enterPlayerList(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"))
    private void universalTranslator$leavePlayerList(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
