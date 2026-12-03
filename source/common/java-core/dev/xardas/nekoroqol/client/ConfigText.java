package dev.xardas.nekoroqol.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.xardas.nekoroqol.NekoroQol;

/**
 * Changes one true/false value in a config file with comments, keeping the comments and everything else as it is:
 * the settings screen writes its switches into client.json this way.
 */
final class ConfigText {
    private ConfigText() { }

    /**
     * Sets "key" to value; with a section, the first "key" after "section" (like "enabled" in "zoom": {...}).
     * False when the file or the key was not found.
     */
    static boolean setBool(Path file, String section, String key, boolean value) {
        try {
            if (!Files.exists(file)) return false;
            String text = Files.readString(file, StandardCharsets.UTF_8);
            int from = 0;
            if (section != null) {
                Matcher s = Pattern.compile("\"" + Pattern.quote(section) + "\"\\s*:").matcher(text);
                if (!s.find()) return false;
                from = s.end();
            }
            Matcher m = Pattern.compile("(\"" + Pattern.quote(key) + "\"\\s*:\\s*)(true|false)").matcher(text);
            if (!m.find(from)) return false;
            String out = text.substring(0, m.start(2)) + value + text.substring(m.end(2));
            Files.writeString(file, out, StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            NekoroQol.LOGGER.warn("Could not change \"{}\" in {}", key, file, e);
            return false;
        }
    }
}
