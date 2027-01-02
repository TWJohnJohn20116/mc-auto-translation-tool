package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** The address of the server the player is on, which the game tells nobody up to Minecraft 1.6.4. */
public final class ServerAddress {
    /** What {@code CurrentServerMixin} makes of the running game. */
    public interface Source {
        ServerData universalTranslator$server();
    }

    private ServerAddress() {
    }

    /** @return the address, or null in a world of the player's own */
    static String of(Minecraft client) {
        ServerData server = ((Source) client).universalTranslator$server();
        return server == null ? null : server.ip;
    }
}
