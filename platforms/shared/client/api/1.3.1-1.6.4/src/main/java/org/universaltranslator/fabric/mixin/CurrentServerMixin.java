package org.universaltranslator.fabric.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.universaltranslator.fabric.ServerAddress;

/** Lets {@link ServerAddress} read which server the player is on. */
@Mixin(Minecraft.class)
abstract class CurrentServerMixin implements ServerAddress.Source {
    @Shadow
    private ServerData currentServer;

    @Override
    public ServerData universalTranslator$server() {
        return currentServer;
    }
}
