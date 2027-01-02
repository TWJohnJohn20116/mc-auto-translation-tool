package org.universaltranslator.fabric.mixin;

import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.GameTextsReader;

import java.util.Properties;

/** Adds the texts of this mod each time the game loads a language, and learns the ones of the game itself. */
@Mixin(Language.class)
abstract class ClientLanguageMixin {
    @Inject(method = "loadTranslations(Ljava/util/Properties;Ljava/lang/String;)V", at = @At("RETURN"))
    private void universalTranslator$readGameTexts(Properties texts, String code, CallbackInfo callback) {
        GameTextsReader.loaded(texts, code);
    }
}
