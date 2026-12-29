package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.TranslationRenderContext;

/**
 * Tags the player list with its {@code TextKind}.
 *
 * <p>Minecraft 26.1 renamed these methods from {@code render*} to {@code extract*}, and both names are given.
 */
@Mixin(Gui.class)
abstract class PlayerListHudContextMixin {
    @Inject(method = {"renderTabList", "extractTabList"}, at = @At("HEAD"))
    private void universalTranslator$enterPlayerList(CallbackInfo callback) {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
    }

    @Inject(method = {"renderTabList", "extractTabList"}, at = @At("RETURN"))
    private void universalTranslator$leavePlayerList(CallbackInfo callback) {
        TranslationRenderContext.pop();
    }
}
