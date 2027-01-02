package org.universaltranslator.fabric;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.GameTexts;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Reads the language files of the game itself, without what resource packs put on top of them. */
public final class GameTextsReader {
    /** Placeholders for numbers, which the game turns into ones for any value. */
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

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
        for (Resource resource : LanguageFiles.of(resources, code)) {
            if (ofTheGame == null || GameResources.isOfTheGame(resource)) {
                ofTheGame = resource;
            }
        }
        Map<String, String> texts = new HashMap<String, String>();
        if (ofTheGame != null) {
            try (InputStream input = GameResources.open(ofTheGame)) {
                // The game has a reader of its own for this only since Minecraft 1.16.
                JsonObject entries = new Gson().fromJson(
                        new InputStreamReader(input, StandardCharsets.UTF_8), JsonObject.class);
                for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        texts.put(entry.getKey(),
                                NUMBER_FORMAT.matcher(entry.getValue().getAsString()).replaceAll("%$1s"));
                    }
                }
            }
        }
        return texts;
    }
}
