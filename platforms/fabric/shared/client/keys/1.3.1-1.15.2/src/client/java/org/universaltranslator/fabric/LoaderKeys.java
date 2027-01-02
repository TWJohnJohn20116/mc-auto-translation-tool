package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;

import java.util.LinkedHashSet;
import java.util.Set;

/** Adds keys to the controls menu without Fabric API. */
public final class LoaderKeys {
    private static final Set<KeyMapping> KEYS = new LinkedHashSet<>();

    private LoaderKeys() {
    }

    static void register(KeyMapping key) {
        KEYS.add(key);
    }

    /** The keys of the game followed by the ones of this mod. */
    public static KeyMapping[] with(KeyMapping[] keysOfGame) {
        Set<KeyMapping> all = new LinkedHashSet<>();
        for (KeyMapping key : keysOfGame) {
            all.add(key);
        }
        all.addAll(KEYS);
        return all.toArray(new KeyMapping[0]);
    }
}
