package org.universaltranslator.fabric.mixin;

import net.minecraft.server.packs.VanillaPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashSet;
import java.util.Set;

/** Lets the game find the texts and pictures of this mod, like the one for Minecraft 1.13. */
@Mixin(VanillaPack.class)
abstract class VanillaPackMixin {
    @Inject(method = "getNamespaces()Ljava/util/Set;", at = @At("RETURN"), cancellable = true)
    private void universalTranslator$addOwn(CallbackInfoReturnable<Set<String>> callback) {
        Set<String> namespaces = new LinkedHashSet<>(callback.getReturnValue());
        namespaces.add("universal_translator");
        callback.setReturnValue(namespaces);
    }
}
