package org.universaltranslator.fabric;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Reads the name of a player in the tab list. Up to Minecraft 1.21.8 the call has another name. */
final class PlayerNames {
    private PlayerNames() {
    }

    /** The names on the tab list; a view, because the caller may stop after the first ones. */
    static Iterable<String> online(ClientPacketListener connection) {
        return () -> connection.getOnlinePlayers().stream().map(PlayerNames::of).iterator();
    }

    /** @return the name, or null for an entry whose profile never arrived */
    private static String of(PlayerInfo player) {
        return player.getProfile() == null ? null : player.getProfile().name();
    }
}
