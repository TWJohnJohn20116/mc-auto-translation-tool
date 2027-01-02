package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.universaltranslator.fabric.ColoredText;

import java.util.List;

/** Translates the lines of an item's tooltip, which has no method that makes them before Minecraft 1.12. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @ModifyArg(
            method = "renderTooltip(Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;renderTooltip(Ljava/util/List;II)V"),
            index = 0)
    private List<String> universalTranslator$translateItemTooltip(List<String> lines) {
        return ColoredText.translateItemTooltip(lines);
    }
}
