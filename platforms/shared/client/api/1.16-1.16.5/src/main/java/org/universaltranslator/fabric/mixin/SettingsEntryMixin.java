package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LanguageMenu;
import org.universaltranslator.fabric.LanguageScreenButton;

/** Settings entry in the title of the language screen. The game sets the whole screen up again on a resize. */
@Mixin(LanguageSelectScreen.class)
abstract class SettingsEntryMixin extends Screen implements LanguageMenu {
    protected SettingsEntryMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void universalTranslator$addSettings(CallbackInfo callback) {
        addButton(new LanguageScreenButton((Screen) (Object) this)).placeInTitle(this.width);
    }
}
