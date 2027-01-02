package org.universaltranslator.fabric.mixin;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.ChatMessages;
import org.universaltranslator.fabric.ChatRow;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.List;

/**
 * Has a chat message wrap its translation; see {@link ChatMessages}.
 *
 * <p>Up to Minecraft 1.20.4 one method both keeps a message and wraps it. Before 1.16 the lines are components and are
 * drawn as strings, which no longer tell that they belong to the chat, so nothing is translated while it draws them.
 */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin {
    @Shadow
    @Final
    private List<GuiMessage> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    /** The message being wrapped; set and read within one call. */
    @Unique
    private Component universalTranslator$message;

    @Shadow
    public abstract int getLinesPerPage();

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V", at = @At("HEAD"))
    private void universalTranslator$rememberMessage(Component message, int id, int time,
            boolean onlyWrap, CallbackInfo callback) {
        universalTranslator$message = id == ChatRow.COMPLETIONS ? null : message;
    }

    @ModifyArg(
            method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/Component;ILnet/minecraft/client/gui/Font;ZZ)Ljava/util/List;"),
            index = 0)
    private Component universalTranslator$wrapTranslation(Component original) {
        // Another mod may have replaced the text already; then it is not ours to exchange.
        return original != null && original == universalTranslator$message ? ChatRow.shown(original) : original;
    }

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V",
            at = @At("STORE"), ordinal = 0)
    private List<Component> universalTranslator$markLines(List<Component> wrapped) {
        return universalTranslator$message == null ? wrapped
                : ChatRow.rows(universalTranslator$message, wrapped);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$enterChat(CallbackInfo callback) {
        int end = Math.min(trimmedMessages.size(), chatScrollbarPos + getLinesPerPage());
        for (int row = Math.max(0, chatScrollbarPos); row < end; row++) {
            ChatRow.look(trimmedMessages.get(row).getMessage());
        }
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalTranslator$leaveChat(CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
    }

    /** Looks for the word under the pointer by measuring one after the other. */
    @Inject(method = "getClickedComponentAt", at = @At("HEAD"))
    private void universalTranslator$beginSearch(CallbackInfoReturnable<Component> callback) {
        TranslationRenderContext.pushTextInput();
    }

    @Inject(method = "getClickedComponentAt", at = @At("RETURN"))
    private void universalTranslator$endSearch(CallbackInfoReturnable<Component> callback) {
        TranslationRenderContext.popTextInput();
    }
}
