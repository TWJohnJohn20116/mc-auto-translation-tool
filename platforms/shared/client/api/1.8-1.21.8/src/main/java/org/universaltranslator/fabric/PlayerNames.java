package org.universaltranslator.fabric;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.Collection;

/** Reads the name of a player in the tab list. Minecraft 1.21.9 renamed the call. */
final class PlayerNames {
    private PlayerNames() {
    }

    /** The names on the tab list; a view, because the caller may stop after the first ones. */
    static Iterable<String> online(ClientPacketListener connection) {
        // Up to Minecraft 1.8.1 the game does not say what is in the list.
        Collection<?> players = connection.getOnlinePlayers();
        return () -> players.stream().map(player -> of((PlayerInfo) player)).iterator();
    }

    /** @return the name, or null for an entry whose profile never arrived */
    private static String of(PlayerInfo player) {
        return player.getProfile() == null ? null : player.getProfile().getName();
    }
}
