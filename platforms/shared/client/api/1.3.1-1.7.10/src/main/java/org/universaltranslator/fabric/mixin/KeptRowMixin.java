package org.universaltranslator.fabric.mixin;

import net.minecraft.client.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.universaltranslator.fabric.ChatRows;
import org.universaltranslator.fabric.KeptRow;

/** Remembers the message a line of the chat belongs to; see {@link ChatRows}. */
@Mixin(GuiMessage.class)
abstract class KeptRowMixin implements KeptRow {
    @Unique
    private Object universalTranslator$line;

    @Override
    public Object universalTranslator$line() {
        return universalTranslator$line;
    }

    @Override
    public void universalTranslator$belongTo(Object line) {
        universalTranslator$line = line;
    }

    /** Only asked for the lines on screen. */
    @Inject(method = "getMessage", at = @At("HEAD"))
    private void universalTranslator$look(CallbackInfoReturnable<?> callback) {
        ChatRows.look(universalTranslator$line);
    }
}
