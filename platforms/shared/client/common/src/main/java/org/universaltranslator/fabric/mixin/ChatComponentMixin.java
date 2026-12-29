package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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
        int anchor = scrolled > 0 && scrolled < trimmedMessages.size()
                ? universalTranslator$messagesUpTo(scrolled) : 0;
        rescaleChat();
        if (anchor > 0) {
            int row = 0;
            while (row < trimmedMessages.size() - 1 && universalTranslator$messagesUpTo(row) < anchor) {
                row++;
            }
            chatScrollbarPos = Math.max(0, Math.min(row, trimmedMessages.size() - getLinesPerPage()));
        }
        newMessageSinceScroll = news && chatScrollbarPos > 0;
    }

    /** How many messages the rows from the newest up to {@code row} belong to. */
    @Unique
    private int universalTranslator$messagesUpTo(int row) {
        int messages = 0;
        for (int index = 0; index <= row; index++) {
            // The newest row comes first, so a message begins with its last line.
            if (ChatMessages.endsMessage(trimmedMessages.get(index))) {
                messages++;
            }
        }
        return messages;
    }
}
