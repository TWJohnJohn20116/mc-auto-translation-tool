package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.Component;

/**
 * A button that draws itself, without depending on the version of the game.
 *
 * <p>Up to Minecraft 1.19.4 the interface is drawn with nothing but a pose.
 */
abstract class DrawnButton extends AbstractButton {
    DrawnButton(int width, int height, Component label) {
        super(0, 0, width, height, label);
    }

    protected abstract void draw(GamePainter painter);

    protected abstract void pressed();

    @Override
    public final void onPress() {
        pressed();
    }

    @Override
    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        GamePainter painter = new GamePainter(pose);
        painter.at(0.0F, () -> draw(painter));
    }
}
