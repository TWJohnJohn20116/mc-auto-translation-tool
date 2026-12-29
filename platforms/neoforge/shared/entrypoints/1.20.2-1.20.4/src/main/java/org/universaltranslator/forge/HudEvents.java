package org.universaltranslator.forge;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.universaltranslator.fabric.GamePainter;
import org.universaltranslator.fabric.HudCapsulePainter;

/**
 * Draws the translation status on top of the HUD.
 *
 * <p>In these versions NeoForge replaces {@code Gui.render} without calling it, so the mixin the other
 * versions use for this would never run.
 */
@Mod.EventBusSubscriber(modid = UniversalTranslatorNeoForgeMod.MOD_ID, value = Dist.CLIENT)
public final class HudEvents {
    private HudEvents() {
    }

    @SubscribeEvent
    public static void hudDrawn(RenderGuiEvent.Post event) {
        // The event is posted while F1 hides the HUD as well.
        HudCapsulePainter.paint(new GamePainter(event.getGuiGraphics()), Minecraft.getInstance().options.hideGui);
    }
}
