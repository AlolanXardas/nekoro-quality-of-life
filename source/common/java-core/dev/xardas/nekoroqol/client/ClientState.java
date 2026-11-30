package dev.xardas.nekoroqol.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.xardas.nekoroqol.NekoroQol;
import dev.xardas.nekoroqol.QolConfig;
import dev.xardas.nekoroqol.inventory.SortOrder;

/** Things the game remembers for the player between sessions, in config/Nekoro/QualityOfLife/client_state.json. */
final class ClientState {
    private static JsonObject json;

    private ClientState() { }

    private static Path file() {
        return QolConfig.dir().resolve("client_state.json");
    }

    private static JsonObject json() {
        if (json == null) {
            json = new JsonObject();
            try {
                if (Files.exists(file())) json = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) {
                NekoroQol.LOGGER.warn("Could not read {}", file(), e);
            }
        }
        return json;
    }

    private static String get(String key, String fallback) {
        JsonObject state = json();
        try {
            return state.has(key) ? state.get(key).getAsString() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void set(String key, String value) {
        json().addProperty(key, value);
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), json().toString(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            NekoroQol.LOGGER.warn("Could not save {}", file(), e);
        }
    }

    static SortOrder.Mode sortMode() {
        return SortOrder.Mode.byId(get("sort_mode", SortOrder.Mode.CATEGORY.id()));
    }

    static void setSortMode(SortOrder.Mode mode) {
        set("sort_mode", mode.id());
    }

    static BookLabels.Mode bookLabels() {
        return BookLabels.Mode.byId(get("book_labels", BookLabels.Mode.COLORED.id));
    }

    static void setBookLabels(BookLabels.Mode mode) {
        set("book_labels", mode.id);
    }
}
