package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;

import java.util.function.BiFunction;
import java.util.function.Consumer;

/** The text box of the game behind a {@link SpokenBox}. */
final class GameBox extends EditBox {
    /** @param changed learns what the player typed */
    GameBox(Font font, int x, int y, int width, int height, Consumer<String> changed) {
        super(0, font, x, y, width, height);
        setResponder((id, value) -> changed.accept(value));
    }

    /** Has the box show something else than its content; to be called before its looks are set. */
    void showAs(BiFunction<String, Integer, String> formatter) {
        setFormatter(formatter);
    }

    boolean clicked(double x, double y, int button) {
        return mouseClicked(x, y, button);
    }

    boolean pressed(int key, int scancode, int modifiers) {
        return keyPressed(key, scancode, modifiers);
    }

    boolean typed(char character, int modifiers) {
        return charTyped(character, modifiers);
    }

    void draw(int mouseX, int mouseY, float delta) {
        renderButton(mouseX, mouseY, delta);
    }
}
