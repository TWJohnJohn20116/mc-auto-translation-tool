package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiKey;

/**
 * A screen whose input does not depend on the version of the game.
 *
 * <p>Up to Minecraft 1.21.8 a key is a bare number and the modifiers are asked for separately.
 */
abstract class InputScreen extends Screen {
    InputScreen(Component title) {
        super(title);
    }

    /**
     * A mouse button went down.
     *
     * @param toWidgets hands the click to the widget under the pointer
     */
    protected abstract boolean clicked(double x, double y, boolean left, Runnable toWidgets);

    /** The pointer moved with a button held; false leaves the movement to the widgets. */
    protected abstract boolean dragged(double x, double y);

    /** A button was let go; false leaves that to the widgets. */
    protected abstract boolean released();

    /** A key went down, before anything else looks at it; true keeps it from everyone else. */
    protected abstract boolean takeKey(boolean escape, InputConstants.Key pressed);

    /** A key that means something to the interface; false leaves it to the widgets and the game. */
    protected abstract boolean typed(UiKey key);

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        return clicked(x, y, button == InputConstants.MOUSE_BUTTON_LEFT, () -> super.mouseClicked(x, y, button));
    }

    @Override
    public final boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        return dragged(x, y) || super.mouseDragged(x, y, button, deltaX, deltaY);
    }

    @Override
    public final boolean mouseReleased(double x, double y, int button) {
        return released() || super.mouseReleased(x, y, button);
    }

    @Override
    public final boolean keyPressed(int key, int scancode, int modifiers) {
        if (takeKey(key == InputConstants.KEY_ESCAPE, InputConstants.getKey(key, scancode))) {
            return true;
        }
        UiKey meaning = meaning(key);
        return meaning != null && typed(meaning) || super.keyPressed(key, scancode, modifiers);
    }

    private static UiKey meaning(int key) {
        if (hasControlDown() || hasAltDown()) {
            return null;
        }
        switch (key) {
            case InputConstants.KEY_TAB:
                return hasShiftDown() ? UiKey.PREVIOUS : UiKey.NEXT;
            case InputConstants.KEY_UP:
                return UiKey.UP;
            case InputConstants.KEY_DOWN:
                return UiKey.DOWN;
            case InputConstants.KEY_LEFT:
                return UiKey.LEFT;
            case InputConstants.KEY_RIGHT:
                return UiKey.RIGHT;
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER:
                return UiKey.ENTER;
            case InputConstants.KEY_SPACE:
                return UiKey.ACTIVATE;
            default:
                return null;
        }
    }
}
