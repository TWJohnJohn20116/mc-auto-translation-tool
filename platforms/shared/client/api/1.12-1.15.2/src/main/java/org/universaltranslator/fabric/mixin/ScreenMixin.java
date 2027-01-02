package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.ColoredText;

import java.util.List;

/** Translates the lines of an item's tooltip, which are strings already before Minecraft 1.16. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Inject(
            method = "getTooltipFromItem(Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true)
    private void universalTranslator$translateItemTooltip(
            ItemStack stack, CallbackInfoReturnable<List<String>> callback) {
        callback.setReturnValue(ColoredText.translateItemTooltip(callback.getReturnValue()));
    }
}
