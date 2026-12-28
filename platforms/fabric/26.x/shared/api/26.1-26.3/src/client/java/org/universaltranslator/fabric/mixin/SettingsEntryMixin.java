package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.HomeButtonFactory;

/** Settings entry of Minecraft 26.1-26.3, on the title screen; api/26.4 puts it on the language screen. */
@Mixin(TitleScreen.class)
abstract class SettingsEntryMixin extends Screen {
    protected SettingsEntryMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void universalTranslator$addQuickSettings(CallbackInfo callback) {
        addRenderableWidget(HomeButtonFactory.create((Screen) (Object) this, this.width));
    }
}
