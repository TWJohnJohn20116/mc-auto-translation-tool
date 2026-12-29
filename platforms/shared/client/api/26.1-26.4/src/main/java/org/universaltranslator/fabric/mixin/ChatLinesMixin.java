package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.ChatMessages;

import java.util.List;

/** Has a chat message wrap its translation; see {@link ChatMessages}. Up to Minecraft 1.21.11 the class is elsewhere. */
@Mixin(GuiMessage.class)
abstract class ChatLinesMixin {
    @Shadow
    @Final
    private Component content;

    @ModifyArg(
            method = "splitLines(Lnet/minecraft/client/gui/Font;I)Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"),
            index = 0)
    private FormattedText universalTranslator$wrapTranslation(FormattedText original) {
        // Another mod may have replaced the text already; then it is not ours to exchange.
        return original == content ? ChatMessages.shown(content) : original;
    }

    @Inject(
            method = "splitLines(Lnet/minecraft/client/gui/Font;I)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private void universalTranslator$markLines(
            Font font, int width, CallbackInfoReturnable<List<FormattedCharSequence>> callback) {
        callback.setReturnValue(ChatMessages.lines(content, callback.getReturnValue()));
    }
}
