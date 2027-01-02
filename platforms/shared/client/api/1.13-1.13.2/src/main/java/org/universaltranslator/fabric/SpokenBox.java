package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * A text box of the game as an {@link AbstractWidget}.
 *
 * <p>In Minecraft 1.13 it is none, and its size is fixed for good when it is made. So this class keeps one inside and
 * replaces it by another with the same content whenever the size has changed.
 */
abstract class SpokenBox extends AbstractWidget {
    private final Font font;
    private Consumer<String> responder = value -> { };
    private BiFunction<String, Integer, String> formatter;
    private int maxLength = 32;
    private boolean bordered = true;
    private int textColor = -1;
    private EditBox box;
    private int boxWidth;
    private int boxHeight;
    /** Set while a new box is given the content of the old one, which nobody has typed. */
    private boolean replacing;

    SpokenBox(Font font, Component label) {
        super(0, 0, 10, 10, label.getString());
        this.font = font;
    }

    /** The box of the game, where this one is and as big as this one is. */
    private EditBox box() {
        if (box == null || boxWidth != width || boxHeight != height) {
            EditBox before = box;
            box = new EditBox(0, font, x, y, width, height);
            boxWidth = width;
            boxHeight = height;
            box.setMaxLength(maxLength);
            box.setBordered(bordered);
            box.setTextColor(textColor);
            if (formatter != null) {
                box.setFormatter(formatter);
            }
            box.setResponder((id, value) -> {
                if (!replacing) {
                    responder.accept(value);
                }
            });
            if (before != null) {
                replacing = true;
                try {
                    box.setValue(before.getValue());
                    box.moveCursorTo(before.getCursorPosition());
                    box.setHighlightPos(before.getSelectionEnd());
                } finally {
                    replacing = false;
                }
            }
            box.setFocus(isFocused());
        }
        box.x = x;
        box.y = y;
        return box;
    }

    public final int getHeight() {
        return height;
    }

    public final void setResponder(Consumer<String> responder) {
        this.responder = responder;
    }

    public final void setFormatter(BiFunction<String, Integer, String> formatter) {
        this.formatter = formatter;
        box().setFormatter(formatter);
    }

    public final void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        box().setMaxLength(maxLength);
    }

    public final void setBordered(boolean bordered) {
        this.bordered = bordered;
        box().setBordered(bordered);
    }

    public void setTextColor(int argb) {
        textColor = argb;
        box().setTextColor(argb);
    }

    public final void setVisible(boolean visible) {
        this.visible = visible;
    }

    public String getValue() {
        return box().getValue();
    }

    public final void setValue(String value) {
        box().setValue(value);
    }

    public final void setCursorPosition(int position) {
        box().moveCursorTo(position);
    }

    public final void setHighlightPos(int position) {
        box().setHighlightPos(position);
    }

    @Override
    public final void setFocus(boolean focused) {
        super.setFocus(focused);
        box().setFocus(focused);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return visible && box().mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        return visible && box().keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        return visible && box().charTyped(character, modifiers);
    }

    @Override
    public void renderButton(int mouseX, int mouseY, float delta) {
        box().renderButton(mouseX, mouseY, delta);
    }
}
