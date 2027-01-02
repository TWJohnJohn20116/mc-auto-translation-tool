package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.universaltranslator.fabric.ColoredText;

import java.util.List;

/** Translates the lines of an item's tooltip, which only an inventory shows up to Minecraft 1.6.4. */
@Mixin(AbstractContainerScreen.class)
abstract class ScreenMixin {
    @ModifyVariable(
            method = "renderTooltip(Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("STORE"), ordinal = 0)
    private List<String> universalTranslator$translateItemTooltip(List<String> lines) {
        return ColoredText.translateItemTooltip(lines);
    }
}
