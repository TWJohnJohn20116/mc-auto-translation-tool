package org.universaltranslator.forge;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.universaltranslator.fabric.GamePainter;
import org.universaltranslator.fabric.HudCapsulePainter;

/**
 * Draws the translation status on top of the HUD.
 *
 * <p>In these versions Forge replaces {@code Gui.render} without calling it, so the mixin the other
 * versions use for this would never run.
 */
@Mod.EventBusSubscriber(modid = UniversalTranslatorForgeMod.MOD_ID, value = Dist.CLIENT)
public final class HudEvents {
    private HudEvents() {
    }

    @SubscribeEvent
    public static void hudDrawn(RenderGameOverlayEvent.Post event) {
        // Posted after each part of the HUD, and with this type once all of them are drawn.
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            HudCapsulePainter.paint(
                    new GamePainter(event.getMatrixStack()), Minecraft.getInstance().options.hideGui);
        }
    }
}
