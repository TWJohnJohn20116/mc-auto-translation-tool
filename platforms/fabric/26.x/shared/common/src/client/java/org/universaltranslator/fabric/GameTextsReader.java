package org.universaltranslator.fabric;

import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.GameTexts;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the language files of the game itself, without what resource packs put on top of them. */
public final class GameTextsReader {
    private GameTextsReader() {
    }

    /** @param codes the languages the game has just loaded, English first and the selected one last */
    public static void read(ResourceManager resources, List<String> codes) {
        if (codes.isEmpty()) {
            return;
        }
        try {
            String selected = codes.get(codes.size() - 1);
            GameTexts.publish(selected, texts(resources, "en_us"), texts(resources, selected));
        } catch (IOException | RuntimeException failure) {
            // Some of the game's own texts are translated then, which is no reason to lose the reload.
            DebugLog.global().logFailure("game-texts", failure);
        }
    }

    private static Map<String, String> texts(ResourceManager resources, String code) throws IOException {
        Resource ofTheGame = null;
        for (Resource resource : resources.getResourceStack(
                Identifier.withDefaultNamespace("lang/" + code + ".json"))) {
            if (ofTheGame == null || "vanilla".equals(resource.sourcePackId())) {
                ofTheGame = resource;
            }
        }
        Map<String, String> texts = new HashMap<String, String>();
        if (ofTheGame != null) {
            try (InputStream input = ofTheGame.open()) {
                Language.loadFromJson(input, texts::put);
            }
        }
        return texts;
    }
}
