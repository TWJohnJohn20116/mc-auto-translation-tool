package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * A screen that hands its input to its widgets like the ones of the game do since Minecraft 1.13.
 *
 * <p>In 1.12.2 a screen knows nothing but the buttons of the game, and reads the mouse and the keyboard of LWJGL 2
 * itself. So this one keeps its widgets and the one that has the keyboard.
 */
abstract class ScreenParts extends Screen {
    private static final int NO_BUTTON = -1;
    private static final char DELETE = 127;
    /** Begins a formatting code, which no text box of the game accepts. */
    private static final char FORMATTING = '\u00a7';

    protected final Component title;
    private final List<AbstractWidget> drawn = new ArrayList<>();
    private final List<GuiEventListener> children = new ArrayList<>();
    private GuiEventListener focused;
    private int heldButton = NO_BUTTON;
    private double pointerX;
    private double pointerY;

    ScreenParts(Component title) {
        this.title = title;
    }

    protected final <T extends AbstractWidget> T addRenderableWidget(T widget) {
        drawn.add(widget);
        return addWidget(widget);
    }

    /** Adds a widget that gets the input but is not drawn. */
    protected final <T extends GuiEventListener> T addWidget(T widget) {
        children.add(widget);
        return widget;
    }

    protected final void removeWidget(GuiEventListener widget) {
        drawn.remove(widget);
        children.remove(widget);
    }

    public final GuiEventListener getFocused() {
        return focused;
    }

    public void setFocused(GuiEventListener listener) {
        focused = listener;
    }

    /** Called again whenever the size of the window changes. */
    @Override
    public final void init(Minecraft client, int width, int height) {
        drawn.clear();
        children.clear();
        // Otherwise holding a key down would type a single character.
        Keyboard.enableRepeatEvents(true);
        super.init(client, width, height);
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
        super.removed();
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        super.render(mouseX, mouseY, delta);
        for (AbstractWidget widget : drawn) {
            widget.render(mouseX, mouseY, delta);
        }
    }

    public boolean shouldCloseOnEsc() {
        return true;
    }

    public abstract void onClose();

    // ------------------------------------------------------------------ mouse

    @Override
    public final void handleMouse() throws IOException {
        // Counted from the lower edge of the window, in its own pixels.
        double x = Mouse.getEventX() * (double) this.width / this.minecraft.displayWidth;
        double y = this.height - Mouse.getEventY() * (double) this.height / this.minecraft.displayHeight - 1.0D;
        int button = Mouse.getEventButton();
        if (Mouse.getEventButtonState()) {
            heldButton = button;
            mouseClicked(x, y, button);
        } else if (button != NO_BUTTON) {
            heldButton = NO_BUTTON;
            mouseReleased(x, y, button);
        } else if (heldButton != NO_BUTTON) {
            mouseDragged(x, y, heldButton, x - pointerX, y - pointerY);
        }
        pointerX = x;
        pointerY = y;
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            mouseScrolled(x, y, Integer.signum(wheel));
        }
    }

    public boolean mouseClicked(double x, double y, int button) {
        // A widget may replace the others while it handles the click.
        for (GuiEventListener widget : new ArrayList<>(children)) {
            if (widget.mouseClicked(x, y, button)) {
                setFocused(widget);
                return true;
            }
        }
        return false;
    }

    public boolean mouseReleased(double x, double y, int button) {
        return focused != null && focused.mouseReleased(x, y, button);
    }

    public boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        return focused != null && focused.mouseDragged(x, y, button, deltaX, deltaY);
    }

    public boolean mouseScrolled(double x, double y, double amount) {
        return false;
    }

    // ------------------------------------------------------------------ keyboard

    @Override
    public final void handleKeyboard() throws IOException {
        int key = Keyboard.getEventKey();
        char character = Keyboard.getEventCharacter();
        boolean down = Keyboard.getEventKeyState();
        if (down) {
            keyPressed(key, 0, 0);
        }
        // An input method sends characters without a key.
        if ((down || key == Keyboard.KEY_NONE) && character >= ' ' && character != DELETE && character != FORMATTING) {
            charTyped(character, 0);
        }
        // Screenshots, the full screen and the narrator.
        this.minecraft.handleGlobalKeys();
    }

    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (key == Keyboard.KEY_ESCAPE && shouldCloseOnEsc()) {
            onClose();
            return true;
        }
        return focused != null && focused.keyPressed(key, scancode, modifiers);
    }

    public boolean charTyped(char character, int modifiers) {
        return focused != null && focused.charTyped(character, modifiers);
    }
}
