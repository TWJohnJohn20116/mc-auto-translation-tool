package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.universaltranslator.core.ui.UiTextArea;

import java.util.function.Consumer;

/**
 * A text box for several lines without a frame and a scroll bar.
 *
 * <p>The game has none before Minecraft 1.19.1, and up to 1.19.4 it cannot do without them. This one is a box for one
 * line as far as the game is concerned, so that it gets the keyboard like every other; the text is in {@link UiTextArea}.
 */
final class TextArea extends TextBox {
    /** How far one step of the wheel goes, as in the box of the game. */
    private static final double WHEEL_STEP = UiTextArea.LINE_HEIGHT / 2.0D;

    private final Font font;
    private final UiTextArea text;
    private final int ink;

    private TextArea(Font font, int width, int height, int argb, Component label, int maxLength,
            Consumer<String> changed) {
        super(font, label, false);
        this.font = font;
        this.ink = argb;
        setWidth(width);
        super.resize(height);
        this.text = new UiTextArea(SelfDrawnCanvas.metrics(font), width, height, maxLength, changed);
    }

    static AbstractWidget create(Font font, int width, int height, int argb, Component label, int maxLength,
            Consumer<String> changed) {
        return new TextArea(font, width, height, argb, label, maxLength, changed);
    }

    /** Replaces the text. */
    static void show(AbstractWidget area, String value) {
        ((TextArea) area).text.setValue(value);
    }

    /** How much of the text is scrolled out of view at most. */
    static int hidden(AbstractWidget area) {
        return ((TextArea) area).text.hidden();
    }

    static double scrolled(AbstractWidget area) {
        return ((TextArea) area).text.scrolled();
    }

    @Override
    void resize(int height) {
        super.resize(height);
        text.resize(height);
    }

    @Override
    public String getValue() {
        return text.value();
    }

    @Override
    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        GamePainter painter = new GamePainter(pose);
        int marked = SelfDrawnAppearance.current().theme().accent & 0xFFFFFF | 0x80000000;
        painter.at(0.0F, () -> text.draw(new SelfDrawnCanvas(painter, font), WidgetPlace.left(this),
                WidgetPlace.top(this), ink, marked, isFocused(), System.currentTimeMillis()));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !isMouseOver(x, y)) {
            return false;
        }
        text.press(x - WidgetPlace.left(this), y - WidgetPlace.top(this), Screen.hasShiftDown());
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        text.press(x - WidgetPlace.left(this), y - WidgetPlace.top(this), true);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        double before = text.scrolled();
        text.scrollTo(before - amount * WHEEL_STEP);
        return text.scrolled() != before;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!isFocused()) {
            return false;
        }
        text.insert(String.valueOf(character));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (!isFocused()) {
            return false;
        }
        KeyboardHandler clipboard = Minecraft.getInstance().keyboardHandler;
        if (Screen.isSelectAll(key)) {
            text.selectAll();
        } else if (Screen.isCopy(key)) {
            clipboard.setClipboard(text.selected());
        } else if (Screen.isPaste(key)) {
            text.insert(clipboard.getClipboard());
        } else if (Screen.isCut(key)) {
            clipboard.setClipboard(text.selected());
            text.insert("");
        } else {
            UiTextArea.Key meaning = meaning(key);
            if (meaning == null) {
                return false;
            }
            text.key(meaning, Screen.hasShiftDown(), Screen.hasControlDown());
        }
        return true;
    }

    private static UiTextArea.Key meaning(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_LEFT:
                return UiTextArea.Key.LEFT;
            case GLFW.GLFW_KEY_RIGHT:
                return UiTextArea.Key.RIGHT;
            case GLFW.GLFW_KEY_UP:
                return UiTextArea.Key.UP;
            case GLFW.GLFW_KEY_DOWN:
                return UiTextArea.Key.DOWN;
            case GLFW.GLFW_KEY_HOME:
                return UiTextArea.Key.HOME;
            case GLFW.GLFW_KEY_END:
                return UiTextArea.Key.END;
            case GLFW.GLFW_KEY_PAGE_UP:
                return UiTextArea.Key.PAGE_UP;
            case GLFW.GLFW_KEY_PAGE_DOWN:
                return UiTextArea.Key.PAGE_DOWN;
            case GLFW.GLFW_KEY_BACKSPACE:
                return UiTextArea.Key.BACKSPACE;
            case GLFW.GLFW_KEY_DELETE:
                return UiTextArea.Key.DELETE;
            case GLFW.GLFW_KEY_ENTER:
            case GLFW.GLFW_KEY_KP_ENTER:
                return UiTextArea.Key.ENTER;
            default:
                return null;
        }
    }
}
