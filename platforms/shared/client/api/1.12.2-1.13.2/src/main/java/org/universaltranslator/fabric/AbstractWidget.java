package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvents;

/**
 * What the game itself has since Minecraft 1.14: the part of a screen that buttons and text boxes have in common.
 *
 * <p>In 1.13 its buttons and its text boxes are unrelated, so the ones of this mod bring their own. The shared sources
 * use this class wherever they name the one of the game; see {@code names/1.12.2-1.13.2}.
 */
public abstract class AbstractWidget implements GuiEventListener {
    public int x;
    public int y;
    public boolean active = true;
    public boolean visible = true;
    protected int width;
    protected int height;
    private final String message;
    private boolean focused;

    protected AbstractWidget(int x, int y, int width, int height, String message) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.message = message;
    }

    protected abstract void renderButton(int mouseX, int mouseY, float delta);

    public final void render(int mouseX, int mouseY, float delta) {
        if (visible) {
            renderButton(mouseX, mouseY, delta);
        }
    }

    public final int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public final String getMessage() {
        return message;
    }

    /** The narrator of 1.13 reads out no widgets; the later versions ask for this. */
    protected String getNarrationMessage() {
        return message;
    }

    public final boolean isFocused() {
        return focused;
    }

    public void setFocus(boolean focused) {
        this.focused = focused;
    }

    public final boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible && mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    /** Turns the wheel; the one of the game does not know where the pointer is. */
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return false;
    }

    public final void playDownSound(SoundManager sounds) {
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Makes the sound of a button. */
    protected final void playDownSound() {
        playDownSound(Minecraft.getInstance().getSoundManager());
    }
}
