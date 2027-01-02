package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LanguageMenu;
import org.universaltranslator.fabric.LanguageScreenButton;

/**
 * Settings entry in the title of the language screen. The game sets the whole screen up again on a resize.
 *
 * <p>In 1.13 it draws no other buttons than its own, so this one is drawn here.
 */
@Mixin(LanguageSelectScreen.class)
abstract class SettingsEntryMixin extends Screen implements LanguageMenu {
    @Unique
    private LanguageScreenButton universalTranslator$settings;

    @Inject(method = "init", at = @At("TAIL"))
    private void universalTranslator$addSettings(CallbackInfo callback) {
        universalTranslator$settings = new LanguageScreenButton((Screen) (Object) this);
        universalTranslator$settings.placeInTitle(this.width);
        children.add(universalTranslator$settings);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void universalTranslator$drawSettings(int mouseX, int mouseY, float delta, CallbackInfo callback) {
        universalTranslator$settings.render(mouseX, mouseY, delta);
    }
}
