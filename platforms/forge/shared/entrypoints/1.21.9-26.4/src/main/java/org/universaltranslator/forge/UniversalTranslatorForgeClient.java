package org.universaltranslator.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.universaltranslator.fabric.GameClient;

import java.nio.file.Path;

/** Starts {@link GameClient} on Forge, where every event but the setup one has a bus of its own. */
public final class UniversalTranslatorForgeClient extends GameClient {
    private static final GameClient CLIENT = new UniversalTranslatorForgeClient();

    private UniversalTranslatorForgeClient() {
        super("forge");
    }

    /** The keys have to be known earlier than {@link ModEvents#clientSetup}. */
    static void registerDirectEvents() {
        RegisterKeyMappingsEvent.BUS.addListener(event -> CLIENT.keys().forEach(event::register));
    }

    @Override
    protected Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> onTick.run());
    }

    @Override
    protected void registerSendMessageHooks() {
        // A listener that answers true cancels the message.
        ClientChatEvent.BUS.addListener(event -> !interceptOutgoingMessage(event.getMessage()));
    }

    @Mod.EventBusSubscriber(
            modid = UniversalTranslatorForgeMod.MOD_ID,
            value = Dist.CLIENT,
            bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void clientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(CLIENT::start);
        }
    }
}
