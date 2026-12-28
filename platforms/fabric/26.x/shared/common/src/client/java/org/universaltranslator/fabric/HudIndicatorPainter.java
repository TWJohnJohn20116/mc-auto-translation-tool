package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.HomeQuickSettingsState;
import org.universaltranslator.core.HudIndicatorContent;
import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.HudLabelCache;
import org.universaltranslator.core.OutgoingTranslationPreview;
import org.universaltranslator.core.TranslationActivity;

/**
 * The HUD translation indicator's painting, shared by every 26.x API layer.
 *
 * <p>The three {@code InGameHudStatusIndicatorMixin} copies only differ in their {@code @Mixin}
 * target ({@code Gui} up to 26.1.2, {@code Hud} from 26.2), so the 130-line body used to be
 * copy-pasted three times and a fix landed in one copy at a time — the 26.2 and 26.3 files were
 * byte-identical apart from a javadoc line. The body lives here once; a mixin keeps just its
 * {@code @Inject} skeleton.
 *
 * <p>It is not a mixin, so it must stay out of the {@code mixin} package: Mixin refuses to load a
 * plain class from there and the client crashes on the first HUD frame. It is public because the
 * injected body that calls it runs inside a Minecraft class. The caches live here rather than in the
 * mixins, because a mixin that declares fields risks colliding with members of the class it targets.
 */
public final class HudIndicatorPainter {
    // The refresh interval and the activity key live in HudLabelCache so this cache and its
    // siblings cannot drift apart; only the translation call differs per generation.
    //
    // Resolving the label costs a {@code TranslatableContents}, a language-table lookup and a fresh
    // {@code String} on every frame the indicator shows "translating". The player can change the
    // language while the game runs, so the value expires after {@code HudLabelCache.REFRESH_MILLIS}
    // instead of being fixed for the session.
    private static String cachedActivityLabel;
    private static long cachedActivityLabelAt;
    /** The label's component, rebuilt only when the label string it wraps changes. */
    private static String cachedLabelValue;
    private static Component cachedLabelComponent;
    private static String cachedPreviewValue;
    private static Component cachedPreviewComponent;
    /**
     * Last measured labels and their widths.
     *
     * <p>They stay valid for {@code HudLabelCache.REFRESH_MILLIS}, the same interval as the activity
     * label: a language change or a resource reload swaps the font's metrics.
     *
     * <p>Two slots, not one: the label is measured on every frame the indicator is shown, and a
     * single slot would be overwritten whenever the preview and the label swap, which is the one
     * case this cache exists for.
     */
    private static final int WIDTH_SLOTS = 2;
    private static final String[] widthText = new String[WIDTH_SLOTS];
    private static final int[] widthValue = new int[WIDTH_SLOTS];
    private static final long[] widthAt = new long[WIDTH_SLOTS];
    private static int widthNext;

    private HudIndicatorPainter() {
    }

    private static String activityLabel() {
        long now = System.currentTimeMillis();
        String cached = cachedActivityLabel;
        if (cached != null && now - cachedActivityLabelAt < HudLabelCache.REFRESH_MILLIS) {
            return cached;
        }
        String resolved = Component.translatable(HudLabelCache.ACTIVITY_KEY).getString();
        cachedActivityLabel = resolved;
        cachedActivityLabelAt = now;
        return resolved;
    }

    private static Component labelComponent(String label) {
        Component cached = cachedLabelComponent;
        if (cached != null && label.equals(cachedLabelValue)) {
            return cached;
        }
        Component created = Component.literal(label);
        cachedLabelValue = label;
        cachedLabelComponent = created;
        return created;
    }

    private static Component previewComponent(String preview) {
        Component cached = cachedPreviewComponent;
        if (cached != null && preview.equals(cachedPreviewValue)) {
            return cached;
        }
        Component created = Component.literal(preview);
        cachedPreviewValue = preview;
        cachedPreviewComponent = created;
        return created;
    }

    /**
     * Width of {@code text} on {@code font}, measured at most once per second per distinct label.
     *
     * <p>Measuring walks every glyph of the string and the label is drawn on every frame, so this is
     * the expensive half of the indicator. The key is the label string rather than the component:
     * the component is already cached by {@link #labelComponent(String)}, so the string is the only
     * value that changes when the setting does.
     */
    private static int labelWidth(Font font, Component text, String key) {
        long now = System.currentTimeMillis();
        for (int slot = 0; slot < WIDTH_SLOTS; slot++) {
            if (key != null && key.equals(widthText[slot])
                    && now - widthAt[slot] < HudLabelCache.REFRESH_MILLIS) {
                return widthValue[slot];
            }
        }
        int measured = font == null || text == null ? 0 : font.width(text);
        int slot = widthNext;
        widthNext = (slot + 1) % WIDTH_SLOTS;
        widthText[slot] = key;
        widthValue[slot] = measured;
        widthAt[slot] = now;
        return measured;
    }

    /** Draws the indicator square, the outgoing preview and the optional label for this frame. */
    public static void paint(GuiGraphicsExtractor graphics, boolean hudHidden) {
        // The injection sits at the RETURN of the HUD render, which still runs while F1 hides the
        // HUD: without this the square and its label stayed on an otherwise empty screen and were
        // painted over the chat and the hotbar, because RETURN is the last thing that happens.
        //
        // The flag is passed in instead of read here: 26.1 to 26.1.2 keep the HUD-hidden flag on
        // {@code Minecraft.options.hideGui} while 26.2 and 26.3 moved it to {@code Hud.isHidden},
        // which is private and only reachable through the mixin's {@code @Shadow}, and this file is
        // compiled once for all three targets, so a field access would only build for one of them.
        if (hudHidden) {
            return;
        }
        // Read the settings first: a disabled indicator draws nothing at all.
        // One read per frame: the runtime publishes a finished snapshot, and this method needs
        // four different fields off the same one.
        HomeQuickSettingsState quickSettings = FabricTranslationRuntime.homeSettings();
        HudIndicatorSettings settings = quickSettings.getHudIndicator();
        if (!settings.isIndicator()) {
            return;
        }
        switch (settings.getVisibility()) {
            case WHILE_TRANSLATING:
                if (!TranslationActivity.isTranslating()) {
                    return;
                }
                break;
            case WHEN_DISABLED:
                // The translation master switch, deliberately not the indicator's own option:
                // the indicator option already gated every value of this enum above.
                if (quickSettings.isEnabled()) {
                    return;
                }
                break;
            case ALWAYS:
            default:
                break;
        }
        HudIndicatorCorner corner = settings.getCorner();
        int margin = settings.getMargin();
        int size = settings.getSize();
        int left = corner.isRight() ? graphics.guiWidth() - margin - size : margin;
        int top = corner.isBottom() ? graphics.guiHeight() - margin - size : margin;
        // The drag offset comes from the settings screen, but the config file is plain text a
        // player can edit, so clamp the final position instead of trusting the stored range: the
        // indicator must never end up somewhere it cannot be dragged back from.
        left += settings.getOffsetX();
        top += settings.getOffsetY();
        left = Math.max(0, Math.min(graphics.guiWidth() - size, left));
        top = Math.max(0, Math.min(graphics.guiHeight() - size, top));
        int right = left + size;
        int bottom = top + size;
        int borderColor = 0xFF000000;
        // One pixel of opaque black keeps the indicator readable against sky and bright terrain.
        graphics.fill(left - 1, top - 1, right + 1, top, borderColor);
        graphics.fill(left - 1, bottom, right + 1, bottom + 1, borderColor);
        graphics.fill(left - 1, top, left, bottom, borderColor);
        graphics.fill(right, top, right + 1, bottom, borderColor);
        boolean translationOn = quickSettings.isEnabled();
        if (translationOn) {
            // Solid colour while translation is on: configurable, green by default.
            graphics.fill(left, top, right, bottom, settings.getColor().argb());
        } else {
            // A hollow red frame while translation is off, so the two states differ in shape as well
            // as in colour and remain distinguishable for players who cannot separate the two hues.
            int disabledColor = 0xFFFF5555;
            graphics.fill(left, top, right, top + 1, disabledColor);
            graphics.fill(left, bottom - 1, right, bottom, disabledColor);
            graphics.fill(left, top + 1, left + 1, bottom - 1, disabledColor);
            graphics.fill(right - 1, top + 1, right, bottom - 1, disabledColor);
        }
        paintOutgoingPreview(graphics);

        // The label is drawn in both states: the target language and the provider are settings, so
        // they stay informative even while translation is off.
        HudIndicatorContent content = settings.getContent();
        if (content != HudIndicatorContent.DOT) {
            String label = null;
            if (content == HudIndicatorContent.LANGUAGE) {
                label = quickSettings.getTargetLanguage();
            } else if (content == HudIndicatorContent.PROVIDER) {
                label = quickSettings.getProvider();
            } else if (content == HudIndicatorContent.ACTIVITY
                    && TranslationActivity.isTranslating()) {
                label = activityLabel();
            }
            if (label != null && !label.isEmpty()) {
                Font font = Minecraft.getInstance().font;
                if (font == null) {
                    return;
                }
                Component text = labelComponent(label);
                // Measure and draw under the same marker as the preview: the label is a setting
                // value or an already resolved lang string, and both font.width and centeredText
                // run through the hooked text paths.
                TranslationRenderContext.pushTextInput();
                try {
                    int labelWidth = labelWidth(font, text, label);
                    // Beside the square, never over it: a 6px square cannot hold "zh-TW", and a
                    // label centred on a right-corner square would run off the screen edge. The
                    // square itself is clamped above, so the label has to be clamped too.
                    int labelCenterX = corner.isRight()
                            ? left - 2 - labelWidth / 2
                            : right + 2 + labelWidth / 2;
                    int minimumCentre = labelWidth / 2;
                    int maximumCentre = Math.max(minimumCentre, graphics.guiWidth() - labelWidth / 2);
                    labelCenterX = Math.max(minimumCentre, Math.min(maximumCentre, labelCenterX));
                    // y is the top of the text line, so centre it against the square by hand. A line
                    // is font.lineHeight tall, and the square can be smaller than one, in which
                    // case the label moves above the square instead of onto it.
                    int labelY = size >= font.lineHeight
                            ? top + (size - font.lineHeight) / 2
                            : Math.max(0, top - font.lineHeight);
                    graphics.centeredText(font, text, labelCenterX, labelY, 0xFFFFFFFF);
                } finally {
                    TranslationRenderContext.popTextInput();
                }
            }
        }
    }

    static void paintOutgoingPreview(GuiGraphicsExtractor graphics) {
        // The outgoing chat translation as far as it has been generated. Drawn from the same
        // render path as the indicator and only while that translation is still running, so the
        // player sees the answer arrive instead of waiting for the whole line.
        String outgoingPreview = OutgoingTranslationPreview.text();
        if (outgoingPreview != null) {
            int previewCenterX = graphics.guiWidth() / 2;
            int previewY = Math.max(0, graphics.guiHeight() - 60);
            Font font = Minecraft.getInstance().font;
            // Minecraft nulls the font while it reloads resources and the HUD keeps drawing, so
            // this frame has to skip the preview instead of measuring with nothing.
            if (font != null) {
                // This string is already the translated answer, and centeredText is itself hooked,
                // so it has to be marked as local text or the preview is translated again every
                // frame — with an English target language the player then sees the translation of
                // the translation drift from frame to frame. pushTextInput is the existing
                // mechanism for "what this mod draws on purpose" (see SignEditScreenMixin).
                TranslationRenderContext.pushTextInput();
                try {
                    graphics.centeredText(font, previewComponent(outgoingPreview),
                            previewCenterX, previewY, 0xFFFFFFFF);
                } finally {
                    TranslationRenderContext.popTextInput();
                }
            }
        }
    }
}
