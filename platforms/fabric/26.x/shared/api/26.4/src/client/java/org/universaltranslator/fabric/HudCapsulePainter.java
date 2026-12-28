package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.HomeQuickSettingsState;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.HudIndicatorVisibility;
import org.universaltranslator.core.HudLabelCache;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.TranslationActivity;
import org.universaltranslator.core.ui.HudCapsule;
import org.universaltranslator.core.ui.UiMetrics;
import org.universaltranslator.core.ui.UiRect;

/**
 * Shows in Minecraft 26.4 what the translation is doing: {@link HudStatus} decides, {@link HudCapsule}
 * draws. The other generations still use {@link HudIndicatorPainter}, a square of one colour.
 *
 * <p>Must stay out of the {@code mixin} package, from which Mixin loads no ordinary class.
 */
public final class HudCapsulePainter {
    private static final HudStatus STATUS = new HudStatus();
    /** Held down to see the status when it is not always on screen; the player can choose another key. */
    private static final KeyMapping SHOW = new KeyMapping("key.universal_translator.show_status",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, KeyMapping.Category.MISC);

    /** The phrase last shown. Resolving it again would ask the language table on every frame. */
    private static HudStatus.View phraseOf;
    private static String phrase = "";
    private static long phraseAt;
    /** The text last measured, which is nearly always the one of the next frame too. */
    private static String measured = "";
    private static int measuredWidth;
    private static long measuredAt;

    private HudCapsulePainter() {
    }

    /** Registers the key and turns on the marks in the chat; called once while the game starts. */
    static void register() {
        KeyMappingHelper.registerKeyMapping(SHOW);
        ChatMessages.markWhen(() -> FabricTranslationRuntime.homeSettings().getHudIndicator().isChatMarks());
    }

    static String keyName() {
        return name(SHOW);
    }

    /** Takes effect and is stored at once, like a key chosen in the controls of the game. */
    static void changeKey(KeyEvent event) {
        SHOW.setKey(InputConstants.getKey(event));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    public static void paint(GuiGraphicsExtractor graphics, boolean hudHidden) {
        if (hudHidden) {
            return;
        }
        HudIndicatorPainter.paintOutgoingPreview(graphics);
        HomeQuickSettingsState home = FabricTranslationRuntime.homeSettings();
        HudIndicatorSettings settings = home.getHudIndicator();
        Font font = Minecraft.getInstance().font;
        // The game has no font while it reloads resources, and keeps drawing the HUD.
        if (!settings.isIndicator() || font == null) {
            return;
        }
        long now = System.nanoTime() / 1_000_000L;
        // Followed while hidden as well, so that holding the key shows what is going on right then.
        HudStatus.View view = STATUS.update(now, home, home.isEnabled(),
                FabricTranslationRuntimeBase.engineStatus(), TranslationActivity.inFlight(),
                TranslationActivity.translated(), TranslationActivity.failed(),
                TranslationActivity.lastFailureReason());
        if (!shown(settings.getVisibility(), view.state())) {
            return;
        }

        UiMetrics metrics = value -> width(font, value, now);
        int size = settings.getSize();
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        HudIndicatorCorner corner = settings.getCorner();
        int margin = settings.getMargin();
        int left = (corner.isRight() ? screenWidth - margin - size : margin) + settings.getOffsetX();
        int top = (corner.isBottom() ? screenHeight - margin - size : margin) + settings.getOffsetY();
        String text = HudCapsule.fit(metrics, text(home, settings, view, now), size, screenWidth);
        UiRect area = HudCapsule.place(metrics, corner, left, top, size, text, screenWidth, screenHeight);
        HudCapsule.draw(new SelfDrawnCanvas(graphics, font), area, view.state(), settings.getColor().argb(), size,
                corner.isRight(), text, now);
    }

    private static boolean shown(HudIndicatorVisibility visibility, HudStatus.State state) {
        switch (visibility) {
            case WHILE_TRANSLATING:
                // A download or a problem is why nothing is being translated, so both count.
                return state != HudStatus.State.IDLE && state != HudStatus.State.OFF;
            case WHEN_DISABLED:
                return state == HudStatus.State.OFF;
            case WHILE_HOLDING:
                return SHOW.isDown();
            default:
                return true;
        }
    }

    private static String text(HomeQuickSettingsState home, HudIndicatorSettings settings,
            HudStatus.View view, long now) {
        HudIndicatorContent content = settings.getContent();
        if (view.state() == HudStatus.State.IDLE) {
            if (content == HudIndicatorContent.LANGUAGE) {
                return home.getTargetLanguage();
            }
            if (content == HudIndicatorContent.PROVIDER) {
                return home.getProvider();
            }
        }
        if (content == HudIndicatorContent.DOT && view.state() != HudStatus.State.FAILED) {
            return "";
        }
        if (view != phraseOf || now - phraseAt >= HudLabelCache.REFRESH_MILLIS) {
            phraseOf = view;
            phraseAt = now;
            phrase = view.text((key, arguments) -> Component.translatable(key, arguments).getString(),
                    name(KeyMapping.get("key.universal_translator.open_settings")),
                    name(KeyMapping.get("key.universal_translator.toggle_translation")));
        }
        if (phrase.isEmpty() && settings.getVisibility() == HudIndicatorVisibility.WHILE_HOLDING) {
            // Whoever holds the key is asking, and an icon alone would be a poor answer.
            return Component.translatable(HudStatus.PREFIX + "on").getString();
        }
        return phrase;
    }

    private static String name(KeyMapping key) {
        return key == null || key.isUnbound() ? "" : key.getTranslatedKeyMessage().getString();
    }

    private static int width(Font font, String value, long now) {
        if (!value.equals(measured) || now - measuredAt >= HudLabelCache.REFRESH_MILLIS) {
            measuredWidth = SelfDrawnCanvas.metrics(font).width(value);
            measured = value;
            measuredAt = now;
        }
        return measuredWidth;
    }
}
