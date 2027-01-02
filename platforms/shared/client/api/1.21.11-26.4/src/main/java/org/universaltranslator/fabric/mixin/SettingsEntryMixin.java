package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LanguageMenu;
import org.universaltranslator.fabric.LanguageScreenButton;

/** Settings entry beside the search box of the language screen. */
@Mixin(LanguageSelectScreen.class)
abstract class SettingsEntryMixin extends Screen implements LanguageMenu {
    @Shadow
    private EditBox search;

    @Unique
    private LanguageScreenButton universalTranslator$settings;

    protected SettingsEntryMixin(Component title) {
        super(title);
    }

    @Inject(method = "addTitle", at = @At("TAIL"))
    private void universalTranslator$addSettings(CallbackInfo callback) {
        universalTranslator$settings =
                addRenderableWidget(new LanguageScreenButton((Screen) (Object) this));
    }

    /** Runs at the end of every init and on each resize, after the search box got its place. */
    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void universalTranslator$placeSettings(CallbackInfo callback) {
        if (universalTranslator$settings != null) {
            universalTranslator$settings.placeBeside(
                    search.getX() + search.getWidth(), search.getY(), search.getHeight());
        }
    }
}
