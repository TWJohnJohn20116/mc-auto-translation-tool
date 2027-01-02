package org.universaltranslator.fabric;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;

/** Reads the name of a player in the tab list, which up to Minecraft 1.7.10 has nothing but names. */
final class PlayerNames {
    private PlayerNames() {
    }

    /** The names on the tab list; a view, because the caller may stop after the first ones. */
    static Iterable<String> online(ClientPacketListener connection) {
        // The game does not say what is in the list.
        List<?> players = connection.onlinePlayers;
        return () -> players.stream().map(player -> ((PlayerInfo) player).name).iterator();
    }
}
