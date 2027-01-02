package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.BoxInk;
import org.universaltranslator.fabric.RenderedTextBridge;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Translates the text a screen hands to the graphics.
 *
 * <p>Every hook is optional ({@code require = 0}). The bridge already answers "the original" when
 * translation cannot run, so a descriptor that drifts between patch versions must cost that one
 * surface instead of aborting the launch — {@code defaultRequire} is 1 in this tree.
 */
@Mixin(GuiGraphics.class)
abstract class DrawContextMixin {
    // One flag per require = 0 hook: only a hook that actually fired can separate a descriptor that
    // drifted between patch versions from a version that never had that entry point.
    private static final AtomicBoolean universalTranslator$tooltipSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$stringSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$textSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$orderedTextSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$centeredStringSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$centeredTextSurface = new AtomicBoolean();
    private static final AtomicBoolean universalTranslator$centeredOrderedSurface = new AtomicBoolean();

    @ModifyVariable(
            method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;II)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private List<Component> universalTranslator$translateTooltipLines(List<Component> lines) {
        RenderedTextBridge.surface("draw-context-tooltip", universalTranslator$tooltipSurface);
        return RenderedTextBridge.translateTooltip(lines);
    }

    @ModifyVariable(
            method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private String universalTranslator$translateString(String text) {
        RenderedTextBridge.surface("draw-context-string", universalTranslator$stringSurface);
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Component universalTranslator$translateText(Component text) {
        RenderedTextBridge.surface("draw-context-text", universalTranslator$textSurface);
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private FormattedCharSequence universalTranslator$translateOrderedText(FormattedCharSequence text) {
        RenderedTextBridge.surface("draw-context-ordered", universalTranslator$orderedTextSurface);
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "drawCenteredString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private String universalTranslator$translateCenteredString(String text) {
        RenderedTextBridge.surface("draw-context-centered-string", universalTranslator$centeredStringSurface);
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Component universalTranslator$translateCenteredText(Component text) {
        RenderedTextBridge.surface("draw-context-centered-text", universalTranslator$centeredTextSurface);
        return RenderedTextBridge.translate(text);
    }

    @ModifyVariable(
            method = "drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private FormattedCharSequence universalTranslator$translateCenteredOrderedText(FormattedCharSequence text) {
        RenderedTextBridge.surface("draw-context-centered-ordered", universalTranslator$centeredOrderedSurface);
        return RenderedTextBridge.translate(text);
    }

    // What follows serves the text boxes of the settings; see BoxInk.

    @ModifyVariable(
            method = {
                    "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
                    "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"},
            at = @At("HEAD"), argsOnly = true, require = 0)
    private boolean universalTranslator$dropShadow(boolean shadow) {
        return BoxInk.shadow(shadow);
    }

    @ModifyVariable(
            method = {
                    "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
                    "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"},
            at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private int universalTranslator$inkText(int color) {
        return BoxInk.text(color);
    }

    @ModifyVariable(
            method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 5, require = 0)
    private int universalTranslator$inkCursor(int color) {
        return BoxInk.cursor(color);
    }
}
