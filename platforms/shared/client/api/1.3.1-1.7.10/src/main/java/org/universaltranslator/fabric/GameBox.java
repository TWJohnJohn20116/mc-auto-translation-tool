package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.opengl.GL11;

import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * The text box of the game behind a {@link SpokenBox}.
 *
 * <p>Up to Minecraft 1.7.10 a box stays where it was made, so this one is made in the corner of the screen and drawn
 * where it has to be. Where something else than the content has to be shown, a second box has that as its content.
 */
final class GameBox extends EditBox {
    // The characters the keyboard makes together with the control key, which is how the box knows these commands.
    private static final char SELECT_ALL = 1;
    private static final char COPY = 3;
    private static final char PASTE = 22;
    private static final char CUT = 24;

    private final Font font;
    private final int boxWidth;
    private final int boxHeight;
    private final Consumer<String> changed;
    private BiFunction<String, Integer, String> formatter;
    private EditBox shown;
    /** Where the box is, in place of the fields of the game, which are out of reach. */
    int x;
    int y;

    /** @param changed learns what the player typed */
    GameBox(Font font, int x, int y, int width, int height, Consumer<String> changed) {
        super(font, 0, 0, width, height);
        this.font = font;
        this.x = x;
        this.y = y;
        this.boxWidth = width;
        this.boxHeight = height;
        this.changed = changed;
    }

    /** Has the box show something else than its content; to be called before its looks are set. */
    void showAs(BiFunction<String, Integer, String> formatter) {
        this.formatter = formatter;
        shown = new EditBox(font, 0, 0, boxWidth, boxHeight);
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

    /** Gives the second box the content and the cursor of this one. */
    private EditBox shown() {
        String text = formatter.apply(getValue(), 0);
        if (!text.equals(shown.getValue())) {
            shown.setValue(text);
        }
        shown.setFocus(isFocused());
        if (shown.getCursorPosition() != getCursorPosition() || shown.getSelectionEnd() != getSelectionEnd()) {
            shown.moveCursorTo(getCursorPosition());
            shown.setHighlightPos(getSelectionEnd());
        }
        return shown;
    }

    boolean clicked(double mouseX, double mouseY, int button) {
        int inBoxX = (int) mouseX - x;
        int inBoxY = (int) mouseY - y;
        if (shown == null) {
            mouseClicked(inBoxX, inBoxY, button);
        } else {
            // Only the box that is drawn knows which character is under the pointer.
            EditBox drawn = shown();
            drawn.mouseClicked(inBoxX, inBoxY, button);
            setFocus(drawn.isFocused());
            moveCursorTo(drawn.getCursorPosition());
            setHighlightPos(drawn.getSelectionEnd());
        }
        // The box gives up the keyboard when a click misses it, and does not answer itself.
        return isFocused() && button == KeyCodes.GLFW_MOUSE_BUTTON_LEFT;
    }

    boolean pressed(int key, int scancode, int modifiers) {
        return entered(command(key), key);
    }

    private static char command(int key) {
        return KeyCombos.isSelectAll(key) ? SELECT_ALL : KeyCombos.isCopy(key) ? COPY
                : KeyCombos.isPaste(key) ? PASTE : KeyCombos.isCut(key) ? CUT : 0;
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
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0.0F);
        (shown == null ? this : shown()).renderButton();
        GL11.glPopMatrix();
    }
}
