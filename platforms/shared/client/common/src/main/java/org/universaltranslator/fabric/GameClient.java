package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * The client of every version that has the self-drawn interface, whichever loader starts it.
 *
 * <p>A loader adds only its events and its settings folder: it registers {@link #keys()}, calls
 * {@link #start()} once, and answers the hooks {@link ClientBootstrap} still leaves open.
 */
public abstract class GameClient extends ClientBootstrap {
    private static final Logger LOGGER = LoggerFactory.getLogger("universal_translator");
    /** The client the loader started; the screens have no other way to reach it. */
    private static volatile GameClient started;

    private final String loader;
    private final KeyMapping openSettings =
            GameInput.key("key.universal_translator.open_settings", InputConstants.KEY_U);
    private final KeyMapping toggleTranslation =
            GameInput.key("key.universal_translator.toggle_translation", InputConstants.KEY_F8);

    /** @param loader the name that tells the loaders apart in an exported diagnostics archive */
    protected GameClient(String loader) {
        this.loader = loader;
    }

    /** Everything the loader has to register before the game reads the keys the player chose. */
    public final List<KeyMapping> keys() {
        return List.of(openSettings, toggleTranslation, HudCapsulePainter.SHOW);
    }

    /** Loads the settings and starts translating; called once while the game starts. */
    public final void start() {
        started = this;
        ChatMessages.markWhen(() -> FabricTranslationRuntime.homeSettings().getHudIndicator().isChatMarks());
        initializeClient();
    }

    /** Opens the settings screen on top of {@code parent}. */
    static void openSettingsScreen(Screen parent) {
        GameClient client = started;
        if (client != null) {
            client.openSettingsFor(parent);
        }
    }

    /** The key that opens the settings, or null before the client started. */
    static KeyMapping settingsKey() {
        GameClient client = started;
        return client == null ? null : client.openSettings;
    }

    /** The key that switches translation, or null before the client started. */
    static KeyMapping toggleKey() {
        GameClient client = started;
        return client == null ? null : client.toggleTranslation;
    }

    static String loader() {
        GameClient client = started;
        return client == null ? "" : client.loader;
    }

    @Override
    protected void info(String message) {
        LOGGER.info(message);
    }

    @Override
    protected void error(String message, Throwable failure) {
        LOGGER.error(message, failure);
    }

    @Override
    protected Object text(String key, Object... arguments) {
        return Component.translatable(key, arguments);
    }

    @Override
    protected void chat(String key, Object... arguments) {
        GameGui.addChatLine(Minecraft.getInstance(), Component.translatable(key, arguments));
    }

    @Override
    protected void overlay(String key, Object... arguments) {
        GameGui.setOverlay(Minecraft.getInstance(), Component.translatable(key, arguments));
    }

    @Override
    protected String translateKey(String key, Object... arguments) {
        return Component.translatable(key, arguments).getString();
    }

    @Override
    protected Object currentScreen() {
        return GameGui.currentScreen(Minecraft.getInstance());
    }

    @Override
    protected void openSettings(Object parent, FabricConfig config) {
        GameGui.open(Minecraft.getInstance(), new UniversalTranslatorConfigScreen((Screen) parent, config));
    }

    @Override
    protected boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

    @Override
    protected boolean isConnected() {
        return Minecraft.getInstance().getConnection() != null;
    }

    @Override
    protected void sendChat(String message) {
        Minecraft.getInstance().getConnection().sendChat(message);
    }

    @Override
    protected void executeOnClientThread(Runnable task) {
        Minecraft.getInstance().execute(task);
    }

    /**
     * Runs {@code onStop} when the process ends. Forge and NeoForge keep this one; Fabric has an event
     * for it that fires while the game still runs.
     */
    @Override
    protected void registerStopHook(Runnable onStop) {
        try {
            Runtime.getRuntime().addShutdownHook(new Thread(onStop, "universal-translator-config-flush"));
        } catch (IllegalStateException alreadyStopping) {
            // The process is ending already, and nothing has been started that would have to be stopped.
        }
    }

    @Override
    protected boolean openSettingsKeyPressed() {
        return openSettings.consumeClick();
    }

    @Override
    protected boolean toggleKeyPressed() {
        return toggleTranslation.consumeClick();
    }
}
