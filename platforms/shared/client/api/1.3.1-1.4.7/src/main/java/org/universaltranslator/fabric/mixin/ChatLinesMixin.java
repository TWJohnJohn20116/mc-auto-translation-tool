package org.universaltranslator.fabric.mixin;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.ChatMessages;
import org.universaltranslator.fabric.ChatRows;
import org.universaltranslator.fabric.ColoredText;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Has a chat message wrap its translation, and wraps it again when one arrives; see {@link ChatMessages}.
 *
 * <p>Up to Minecraft 1.4.7 the chat keeps nothing but the lines, so the messages themselves are kept here.
 */
@Mixin(ChatComponent.class)
abstract class ChatLinesMixin {
    /** As many as the chat keeps lines. */
    @Unique
    private static final int UNIVERSAL_TRANSLATOR_KEPT = 100;
    /** How many lines an open chat shows. */
    @Unique
    private static final int UNIVERSAL_TRANSLATOR_PAGE = 20;

    /** The lines, the newest first. */
    @Shadow
    @Final
    private List<?> messages;
    @Shadow
    private int chatScrollbarPos;
    @Shadow
    private boolean newMessageSinceScroll;

    /** What the lines were wrapped from, the oldest first. */
    @Unique
    private final List<GuiMessage> universalTranslator$originals = new ArrayList<GuiMessage>();
    /** The one that is being wrapped again, or null. */
    @Unique
    private GuiMessage universalTranslator$again;
    /** Whether the message being wrapped is one to translate; set and read within one call. */
    @Unique
    private boolean universalTranslator$translated;

    @Shadow
    public abstract void addMessage(String message, int id);

    /** Wrapping measures the pieces of a message, which are no lines of their own. */
    @Inject(method = "addMessage(Ljava/lang/String;I)V", at = @At("HEAD"))
    private void universalTranslator$beginWrapping(String message, int id, CallbackInfo callback) {
        universalTranslator$translated = id != ChatRows.COMPLETIONS;
        TranslationRenderContext.pushTextInput();
    }

    @ModifyArg(
            method = "addMessage(Ljava/lang/String;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;split(Ljava/lang/String;I)Ljava/util/List;"),
            index = 0)
    private String universalTranslator$wrapTranslation(String original) {
        return universalTranslator$translated ? ChatRows.shown(original) : original;
    }

    /** A message fades out by its age, which wrapping it again must not change. */
    @ModifyArg(
            method = "addMessage(Ljava/lang/String;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/GuiMessage;<init>(ILjava/lang/String;I)V"),
            index = 0)
    private int universalTranslator$keepAge(int time) {
        return universalTranslator$again == null ? time : universalTranslator$again.getAddedTime();
    }

    @Inject(method = "addMessage(Ljava/lang/String;I)V", at = @At("RETURN"))
    private void universalTranslator$markLines(String message, int id, CallbackInfo callback) {
        TranslationRenderContext.popTextInput();
        ChatRows.mark(id == ChatRows.COMPLETIONS ? null : ColoredText.component(message), messages);
        if (universalTranslator$again == null) {
            universalTranslator$originals.add(new GuiMessage(Minecraft.getInstance().gui.getGuiTicks(), message, id));
            if (universalTranslator$originals.size() > UNIVERSAL_TRANSLATOR_KEPT) {
                universalTranslator$originals.remove(0);
            }
        }
    }

    @Inject(method = "removeMessage", at = @At("HEAD"))
    private void universalTranslator$forget(int id, CallbackInfo callback) {
        if (universalTranslator$again == null) {
            universalTranslator$originals.removeIf(original -> original.getId() == id);
        }
    }

    @Inject(method = "clearMessages", at = @At("HEAD"))
    private void universalTranslator$forgetAll(CallbackInfo callback) {
        universalTranslator$originals.clear();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void universalTranslator$layOutTranslations(CallbackInfo callback) {
        if (!ChatMessages.takeLayoutRequest()) {
            return;
        }
        // A scrolled chat stays at the message it was scrolled to, and the game would count every line as news.
        int scrolled = chatScrollbarPos;
        boolean news = newMessageSinceScroll;
        int anchor = ChatMessages.messagesUpTo(messages, scrolled);
        messages.clear();
        chatScrollbarPos = 0;
        for (GuiMessage original : universalTranslator$originals) {
            universalTranslator$again = original;
            addMessage(original.getMessage(), original.getId());
        }
        universalTranslator$again = null;
        if (anchor > 0) {
            chatScrollbarPos = ChatMessages.rowAt(messages, anchor, UNIVERSAL_TRANSLATOR_PAGE);
        }
        newMessageSinceScroll = news && chatScrollbarPos > 0;
    }
}
