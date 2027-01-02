package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** The name the player is logged in with. Up to Minecraft 1.5.2 it is a bare field. */
final class PlayerName {
    private PlayerName() {
    }

    static String of(Minecraft client) {
        return client.getUser().getName();
    }
}
