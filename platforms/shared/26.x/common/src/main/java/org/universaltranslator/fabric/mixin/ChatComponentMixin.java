package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatMessages;

import java.util.List;

/** Lays the chat out again when a translation arrived for a message on screen. */
@Mixin(value = ChatComponent.class, remap = false)
abstract class ChatComponentMixin {
    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    @Shadow
    private boolean newMessageSinceScroll;

    @Shadow
    private void refreshTrimmedMessages() {
        throw new AssertionError();
    }

    @Shadow
    public abstract int getLinesPerPage();

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At("HEAD"))
    private void universalTranslator$layOutTranslations(CallbackInfo callback) {
        if (!ChatMessages.takeLayoutRequest()) {
            return;
        }
        // A scrolled chat stays at the message it was scrolled to, whose line number changes with
        // the length of the messages below it. While the chat is open the game would also count
        // every line it adds as news and scroll on, unless it stands at the bottom.
        int scrolled = chatScrollbarPos;
        boolean news = newMessageSinceScroll;
        GuiMessage anchor = scrolled > 0 && scrolled < trimmedMessages.size()
                ? trimmedMessages.get(scrolled).parent() : null;
        chatScrollbarPos = 0;
        refreshTrimmedMessages();
        if (anchor != null) {
            for (int line = 0; line < trimmedMessages.size(); line++) {
                if (trimmedMessages.get(line).parent() == anchor) {
                    chatScrollbarPos = Math.max(0,
                            Math.min(line, trimmedMessages.size() - getLinesPerPage()));
                    break;
                }
            }
        }
        newMessageSinceScroll = news && chatScrollbarPos > 0;
    }
}
