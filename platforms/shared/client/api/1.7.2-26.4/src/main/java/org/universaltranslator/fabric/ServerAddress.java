package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** The address of the server the player is on. */
final class ServerAddress {
    private ServerAddress() {
    }

    /** @return the address, or null in a world of the player's own */
    static String of(Minecraft client) {
        ServerData server = client.getCurrentServer();
        return server == null ? null : server.ip;
    }
}
