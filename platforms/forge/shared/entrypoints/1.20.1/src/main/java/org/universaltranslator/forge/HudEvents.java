package org.universaltranslator.forge;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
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
    public static void hudDrawn(RenderGuiEvent.Post event) {
        // The event is posted while F1 hides the HUD as well.
        HudCapsulePainter.paint(new GamePainter(event.getGuiGraphics()), Minecraft.getInstance().options.hideGui);
    }
}
