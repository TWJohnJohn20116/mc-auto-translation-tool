package org.universaltranslator.forge;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.fabric.BookPages;
import org.universaltranslator.fabric.BoxInk;
import org.universaltranslator.fabric.ChatMessages;
import org.universaltranslator.fabric.ChatRow;
import org.universaltranslator.fabric.ColoredText;
import org.universaltranslator.fabric.GameClient;
import org.universaltranslator.fabric.GameTextsReader;
import org.universaltranslator.fabric.PageLines;
import org.universaltranslator.fabric.RenderedTextBridge;
import org.universaltranslator.fabric.TranslationRenderContext;

import java.lang.reflect.Field;
import java.util.List;

/**
 * What the game calls at the places {@code GameTransformer} writes into it.
 *
 * <p>Forge for Minecraft 1.8.9 and 1.12.2 brings no mixins, which do the same on the other loaders and in the other versions.
 * Each method names the mixin it stands for.
 */
public final class GameHooks {
    /** The font is used while the mods are still being loaded. */
    private static volatile boolean started;

    private GameHooks() {
    }

    static void begin() {
        started = true;
    }

    // ------------------------------------------------------------------ text

    /** {@code TextRendererMixin}, {@code TextWidthMixin} and {@code SplitLinesMixin}. */
    public static String translate(String text) {
        return started ? ColoredText.translate(text) : text;
    }

    /** {@code BoxTextMixin}. */
    public static int inkText(int color) {
        return started ? BoxInk.text(color) : color;
    }

    /** {@code BoxTextMixin}. */
    public static boolean dropShadow(boolean shadow) {
        return started ? BoxInk.shadow(shadow) : shadow;
    }

    /** {@code BoxCursorMixin}. */
    public static int inkCursor(int color) {
        return started ? BoxInk.cursor(color) : color;
    }

    /** {@code ScreenMixin}. */
    public static List<String> translateTooltip(List<String> lines) {
        return ColoredText.translateItemTooltip(lines);
    }

    /** {@code SplashRendererMixin}. */
    public static void keepSplash(TitleScreen screen) {
        RenderedTextBridge.keep(Splash.text(screen));
    }

    /** {@code ClientLanguageMixin}. */
    public static void readGameTexts(ResourceManager resources, List<String> codes) {
        GameTextsReader.read(resources, codes);
    }

    // ------------------------------------------------------------------ what is being drawn

    /** {@code TextFieldWidgetMixin}, {@code SignEditScreenMixin} and {@code WrappedMeasureMixin}. */
    public static void enterInput() {
        TranslationRenderContext.pushTextInput();
    }

    public static void leaveInput() {
        TranslationRenderContext.popTextInput();
    }

    /** {@code InGameHudContextMixin}. */
    public static void enterScoreboard() {
        TranslationRenderContext.push(TextKind.SCOREBOARD_LINE);
    }

    public static void enterTitle() {
        TranslationRenderContext.push(TextKind.TITLE);
    }

    public static void enterActionBar() {
        TranslationRenderContext.push(TextKind.ACTION_BAR);
    }

    /** {@code BossBarHudContextMixin}. */
    public static void enterBossBar() {
        TranslationRenderContext.push(TextKind.BOSS_BAR);
    }

    /** {@code PlayerListHudContextMixin}. */
    public static void enterPlayerList() {
        TranslationRenderContext.push(TextKind.PLAYER_LIST_HEADER);
    }

    public static void leave() {
        TranslationRenderContext.pop();
    }

    // ------------------------------------------------------------------ chat

    /** {@code OutgoingChatMixin}. */
    public static boolean allowsToSend(String message) {
        return GameClient.allowsToSend(message);
    }

    /** {@code ChatLinesMixin}: wraps the translation of {@code content} in place of the message itself. */
    public static List<Component> wrapMessage(Component content, int width, Font font, boolean keepSpaces,
            boolean allowCodes, Component message, int id) {
        if (id == ChatRow.COMPLETIONS) {
            return ComponentRenderUtils.wrapComponents(content, width, font, keepSpaces, allowCodes);
        }
        // Another mod may have replaced the text already; then it is not ours to exchange.
        Component shown = content == message ? ChatRow.shown(message) : content;
        return ChatRow.rows(message,
                ComponentRenderUtils.wrapComponents(shown, width, font, keepSpaces, allowCodes));
    }

    /** {@code ChatComponentMixin} and {@code ChatLinesMixin}. */
    public static void enterChat(ChatComponent chat) {
        if (ChatMessages.takeLayoutRequest()) {
            Chat.layOut(chat);
        }
        Chat.look(chat);
        TranslationRenderContext.pushTextInput();
    }

    /** The private parts of the chat, by the names Forge runs the game with. */
    private static final class Chat {
        private static final Field ROWS = field(ChatComponent.class, "field_146253_i");
        private static final Field SCROLLED = field(ChatComponent.class, "field_146250_j");
        private static final Field NEWS = field(ChatComponent.class, "field_146251_k");

        static void look(ChatComponent chat) {
            List<?> rows = (List<?>) get(ROWS, chat);
            int scrolled = (Integer) get(SCROLLED, chat);
            int end = Math.min(rows.size(), scrolled + chat.getLinesPerPage());
            for (int row = Math.max(0, scrolled); row < end; row++) {
                ChatRow.look(((GuiMessage) rows.get(row)).getMessage());
            }
        }

        /** Keeps the message the chat is scrolled to in its place, like the mixin does. */
        static void layOut(ChatComponent chat) {
            List<?> rows = (List<?>) get(ROWS, chat);
            boolean news = (Boolean) get(NEWS, chat);
            int anchor = ChatMessages.messagesUpTo(rows, (Integer) get(SCROLLED, chat));
            chat.rescaleChat();
            if (anchor > 0) {
                set(SCROLLED, chat, ChatMessages.rowAt(rows, anchor, chat.getLinesPerPage()));
            }
            set(NEWS, chat, news && (Integer) get(SCROLLED, chat) > 0);
        }
    }

    // ------------------------------------------------------------------ books

    /** {@code BookEditScreenMixin} and {@code BookViewScreenMixin}: one screen is for writing a book and for reading it. */
    public static void enterBook(BookEditScreen screen) {
        if (Book.isWritten(screen)) {
            TranslationRenderContext.pushTextInput();
            return;
        }
        if (BookPages.changed()) {
            set(Book.CACHED_PAGE, screen, -1);
        }
        List<?> lines = (List<?>) get(Book.LINES, screen);
        if (lines != null) {
            PageLines.keep(lines);
        }
    }

    public static void leaveBook(BookEditScreen screen) {
        if (Book.isWritten(screen)) {
            TranslationRenderContext.popTextInput();
        }
    }

    /** {@code BookViewScreenMixin}: wraps the translation of {@code page} in place of the page itself. */
    public static List<Component> wrapPage(
            Component page, int width, Font font, boolean keepSpaces, boolean allowCodes) {
        List<Component> lines = ComponentRenderUtils.wrapComponents(
                BookPages.shown(page), width, font, keepSpaces, allowCodes);
        PageLines.keep(lines);
        return lines;
    }

    private static final class Book {
        private static final Field UNSIGNED = field(BookEditScreen.class, "field_146475_i");
        private static final Field CACHED_PAGE = field(BookEditScreen.class, "field_175387_B");
        private static final Field LINES = field(BookEditScreen.class, "field_175386_A");

        /** Whether the player is writing the book, and not reading it. */
        static boolean isWritten(BookEditScreen screen) {
            return (Boolean) get(UNSIGNED, screen);
        }
    }

    private static final class Splash {
        private static final Field TEXT = field(TitleScreen.class, "field_73975_c");

        static String text(TitleScreen screen) {
            return (String) get(TEXT, screen);
        }
    }

    private static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException missing) {
            throw new IllegalStateException(missing);
        }
    }

    private static Object get(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException inaccessible) {
            throw new IllegalStateException(inaccessible);
        }
    }

    private static void set(Field field, Object owner, Object value) {
        try {
            field.set(owner, value);
        } catch (IllegalAccessException inaccessible) {
            throw new IllegalStateException(inaccessible);
        }
    }
}
