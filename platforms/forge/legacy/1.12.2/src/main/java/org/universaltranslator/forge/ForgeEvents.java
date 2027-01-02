package org.universaltranslator.forge;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import java.util.List;

/** What is in the events of Forge, which are read through methods from Minecraft 1.9 on. */
final class ForgeEvents {
    private ForgeEvents() {
    }

    static RenderGameOverlayEvent.ElementType type(RenderGameOverlayEvent event) {
        return event.getType();
    }

    static Screen screen(GuiScreenEvent event) {
        return event.getGui();
    }

    static List<Button> buttons(GuiScreenEvent.InitGuiEvent event) {
        return event.getButtonList();
    }
}
