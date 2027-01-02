package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatMessages;

import java.util.List;

/** Lays the chat out again when a translation arrived for a message on screen. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @Shadow
    @Final
    private List<?> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    @Shadow
    private boolean newMessageSinceScroll;

    /** Wraps every message again and scrolls to the bottom. */
    @Shadow
    public abstract void rescaleChat();

    @Shadow
    public abstract int getLinesPerPage();

    // Its parameters differ from version to version, and Minecraft 26.1 renamed it. Where two methods share
    // the name one calls the other, and only the first to run finds a request.
    @Inject(method = {"render", "extractRenderState"}, at = @At("HEAD"))
    private void universalTranslator$layOutTranslations(CallbackInfo callback) {
        if (!ChatMessages.takeLayoutRequest()) {
            return;
        }
        // A scrolled chat stays at the message it was scrolled to, whose line number changes with
        // the length of the messages below it. While the chat is open the game would also count
        // every line it adds as news and scroll on, unless it stands at the bottom.
        int scrolled = chatScrollbarPos;
        boolean news = newMessageSinceScroll;
        int anchor = ChatMessages.messagesUpTo(trimmedMessages, scrolled);
        rescaleChat();
        if (anchor > 0) {
            chatScrollbarPos = ChatMessages.rowAt(trimmedMessages, anchor, getLinesPerPage());
        }
        newMessageSinceScroll = news && chatScrollbarPos > 0;
    }
}
