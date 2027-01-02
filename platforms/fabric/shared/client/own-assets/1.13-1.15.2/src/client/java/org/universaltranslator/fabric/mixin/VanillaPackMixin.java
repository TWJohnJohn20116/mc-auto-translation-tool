package org.universaltranslator.fabric.mixin;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Lets the game find the texts and pictures of this mod, which Fabric API does in later versions.
 *
 * <p>The game's own pack reads its files from the class path, where the ones of a mod lie as well. It only has
 * to be asked for them.
 */
@Mixin(VanillaPack.class)
abstract class VanillaPackMixin {
    @Inject(
            method = "getNamespaces(Lnet/minecraft/server/packs/PackType;)Ljava/util/Set;",
            at = @At("RETURN"),
            cancellable = true)
    private void universalTranslator$addOwn(PackType type, CallbackInfoReturnable<Set<String>> callback) {
        if (type == PackType.CLIENT_RESOURCES) {
            Set<String> namespaces = new LinkedHashSet<>(callback.getReturnValue());
            namespaces.add("universal_translator");
            callback.setReturnValue(namespaces);
        }
    }
}
