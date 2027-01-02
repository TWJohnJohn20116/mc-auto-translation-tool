package org.universaltranslator.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.universaltranslator.fabric.GameClient;
import org.universaltranslator.fabric.GamePainter;
import org.universaltranslator.fabric.HudCapsulePainter;
import org.universaltranslator.fabric.SettingsEntryButton;

import java.nio.file.Path;

/**
 * Starts {@link GameClient} on Forge for Minecraft 1.8.9 and 1.12.2.
 *
 * <p>There are no mixins here. What has no event of Forge is in {@link GameHooks}.
 */
public final class UniversalTranslatorForgeClient extends GameClient {
    private Runnable tickListener = () -> { };

    private UniversalTranslatorForgeClient() {
        super("forge");
    }

    static void launch() {
        UniversalTranslatorForgeClient client = new UniversalTranslatorForgeClient();
        client.keys().forEach(ClientRegistry::registerKeyBinding);
        MinecraftForge.EVENT_BUS.register(client);
        client.start();
        GameHooks.begin();
    }

    @Override
    protected Path configDirectory() {
        return Loader.instance().getConfigDir().toPath();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        tickListener = onTick;
    }

    @Override
    protected void registerSendMessageHooks() {
        // GameHooks asks allowsToSend. The event of Forge comes before the message is kept for the arrow keys.
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tickListener.run();
        }
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post event) {
        if (ForgeEvents.type(event) == RenderGameOverlayEvent.ElementType.ALL) {
            HudCapsulePainter.paint(new GamePainter(), Minecraft.getInstance().options.hideGui);
        }
    }

    /** Settings entry in the title of the language screen, which the game sets up again on a resize. */
    @SubscribeEvent
    public void onScreen(GuiScreenEvent.InitGuiEvent.Post event) {
        Screen screen = ForgeEvents.screen(event);
        if (screen instanceof LanguageSelectScreen) {
            ForgeEvents.buttons(event).add(new SettingsEntryButton(screen, screen.width));
        }
    }
}
