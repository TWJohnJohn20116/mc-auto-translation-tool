package org.universaltranslator.fabric;

import net.minecraft.client.multiplayer.PlayerInfo;

/** Reads the name of a player in the tab list. Minecraft 1.21.9 renamed the call. */
final class PlayerNames {
    private PlayerNames() {
    }

    /** @return the name, or null for an entry whose profile never arrived */
    static String of(PlayerInfo player) {
        return player.getProfile() == null ? null : player.getProfile().getName();
    }
}
