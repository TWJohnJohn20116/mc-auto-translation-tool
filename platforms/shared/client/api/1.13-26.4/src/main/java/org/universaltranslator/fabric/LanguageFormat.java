package org.universaltranslator.fabric;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.BiConsumer;

/** What the language files of the game look like: one JSON object since Minecraft 1.13. */
final class LanguageFormat {
    private LanguageFormat() {
    }

    static String path(String code) {
        return "lang/" + code + ".json";
    }

    static void read(InputStream input, BiConsumer<String, String> texts) throws IOException {
        // The game has a reader of its own for this only since Minecraft 1.16.
        JsonObject entries = new Gson().fromJson(
                new InputStreamReader(input, StandardCharsets.UTF_8), JsonObject.class);
        for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                texts.accept(entry.getKey(), entry.getValue().getAsString());
            }
        }
    }
}
