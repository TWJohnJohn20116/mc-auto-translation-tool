package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiKey;

/**
 * A screen whose input does not depend on the version of the game.
 *
 * <p>From Minecraft 1.21.9 on input arrives as events that know what they mean.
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
    public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // Compared with the constant because Minecraft 26.3 renumbered the buttons: the left one is 1, not 0.
        return clicked(event.x(), event.y(), event.button() == InputConstants.MOUSE_BUTTON_LEFT,
                () -> super.mouseClicked(event, doubleClick));
    }

    @Override
    public final boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        return dragged(event.x(), event.y()) || super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public final boolean mouseReleased(MouseButtonEvent event) {
        return released() || super.mouseReleased(event);
    }

    @Override
    public final boolean keyPressed(KeyEvent event) {
        if (takeKey(event.isEscape(), InputConstants.getKey(event))) {
            return true;
        }
        UiKey meaning = event.isEscape() ? null : meaning(event);
        return meaning != null && typed(meaning) || super.keyPressed(event);
    }

    private static UiKey meaning(KeyEvent event) {
        if (event.hasControlDown() || event.hasAltDown()) {
            return null;
        }
        if (event.isCycleFocus()) {
            return event.hasShiftDown() ? UiKey.PREVIOUS : UiKey.NEXT;
        }
        if (event.isUp()) {
            return UiKey.UP;
        }
        if (event.isDown()) {
            return UiKey.DOWN;
        }
        if (event.isLeft()) {
            return UiKey.LEFT;
        }
        if (event.isRight()) {
            return UiKey.RIGHT;
        }
        if (event.isConfirmation()) {
            return UiKey.ENTER;
        }
        return event.isSelection() ? UiKey.ACTIVATE : null;
    }
}
