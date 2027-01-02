package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;

import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * The text box of the game behind a {@link SpokenBox}.
 *
 * <p>Before Minecraft 1.13 a key and its character are one event, and the box always shows its content as it is. Where
 * something else has to be shown, a second box has that as its content and is drawn instead.
 */
final class GameBox extends EditBox {
    private final Font font;
    private final int boxWidth;
    private final int boxHeight;
    private final Consumer<String> changed;
    private BiFunction<String, Integer, String> formatter;
    private EditBox shown;

    /** @param changed learns what the player typed */
    GameBox(Font font, int x, int y, int width, int height, Consumer<String> changed) {
        super(0, font, x, y, width, height);
        this.font = font;
        this.boxWidth = width;
        this.boxHeight = height;
        this.changed = changed;
    }

    /** Has the box show something else than its content; to be called before its looks are set. */
    void showAs(BiFunction<String, Integer, String> formatter) {
        this.formatter = formatter;
        shown = new EditBox(0, font, this.x, this.y, boxWidth, boxHeight);
    }

    @Override
    public void setMaxLength(int length) {
        super.setMaxLength(length);
        if (shown != null) {
            shown.setMaxLength(length);
        }
    }

    @Override
    public void setBordered(boolean bordered) {
        super.setBordered(bordered);
        if (shown != null) {
            shown.setBordered(bordered);
        }
    }

    @Override
    public void setTextColor(int argb) {
        super.setTextColor(argb);
        if (shown != null) {
            shown.setTextColor(argb);
        }
    }

    /** Gives the second box the content, the cursor and the place of this one. */
    private EditBox shown() {
        String text = formatter.apply(getValue(), 0);
        if (!text.equals(shown.getValue())) {
            shown.setValue(text);
        }
        shown.x = this.x;
        shown.y = this.y;
        shown.setFocus(isFocused());
        if (shown.getCursorPosition() != getCursorPosition() || shown.getSelectionEnd() != getSelectionEnd()) {
            shown.moveCursorTo(getCursorPosition());
            shown.setHighlightPos(getSelectionEnd());
        }
        return shown;
    }

    boolean clicked(double x, double y, int button) {
        if (shown == null) {
            mouseClicked((int) x, (int) y, button);
        } else {
            // Only the box that is drawn knows which character is under the pointer.
            EditBox drawn = shown();
            drawn.mouseClicked((int) x, (int) y, button);
            setFocus(drawn.isFocused());
            moveCursorTo(drawn.getCursorPosition());
            setHighlightPos(drawn.getSelectionEnd());
        }
        // The box gives up the keyboard when a click misses it. It only answers itself since Minecraft 1.12.
        return isFocused() && button == KeyCodes.GLFW_MOUSE_BUTTON_LEFT;
    }

    boolean pressed(int key, int scancode, int modifiers) {
        return entered((char) 0, key);
    }

    boolean typed(char character, int modifiers) {
        return entered(character, 0);
    }

    private boolean entered(char character, int key) {
        String before = getValue();
        boolean taken = keyTyped(character, key);
        if (!before.equals(getValue())) {
            changed.accept(getValue());
        }
        return taken;
    }

    void draw(int mouseX, int mouseY, float delta) {
        (shown == null ? this : shown()).renderButton();
    }
}
