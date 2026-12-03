package dev.xardas.nekoroqol.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import dev.xardas.nekoroqol.QolConfig;

/**
 * Enchanted books show a short enchantment name and its level over the slot, and their cover takes the enchantment's
 * colour. Books with several enchantments switch between them in turn.
 */
public final class BookLabels {
    /** Cover colour that gives the vanilla brown on the grey cover texture. */
    private static final int VANILLA_COVER = 0x6E5119;
    private static final Set<String> SMALL_WORDS = Set.of("of", "the", "and", "a", "an");
    private static final Map<String, Integer> DEFAULT_COLORS = new HashMap<>();

    static {
        String[] pairs = {
                "protection", "8A9BB0", "fire_protection", "E8642C", "feather_falling", "E8E8F0", "blast_protection", "6B6B3A",
                "projectile_protection", "A8D0E8", "respiration", "3FA9C9", "aqua_affinity", "2DD4C0", "thorns", "3E7D2E",
                "depth_strider", "1F4FA8", "frost_walker", "B4ECFF", "soul_speed", "5A3E2B", "swift_sneak", "4B2F6E",
                "sharpness", "D93636", "smite", "F2D16B", "bane_of_arthropods", "7A4A1F", "knockback", "C08040",
                "fire_aspect", "FF8A00", "looting", "2E9E4F", "sweeping_edge", "B8B8B8", "efficiency", "F5C400",
                "silk_touch", "F7C6E0", "unbreaking", "6E6E78", "fortune", "33CC66", "power", "B03A2E", "punch", "9C6B3C",
                "flame", "FF5A1F", "infinity", "9B59D0", "luck_of_the_sea", "1E90C8", "lure", "4FB3A8", "loyalty", "5B7BE0",
                "impaling", "2B6CB0", "riptide", "17A2B8", "channeling", "FFE14D", "multishot", "C77DFF", "quick_charge", "FFB347",
                "piercing", "8C8C5A", "mending", "6CE06C", "density", "5C5C5C", "breach", "A0522D", "wind_burst", "D8F3FF"
        };
        for (int i = 0; i < pairs.length; i += 2) DEFAULT_COLORS.put("minecraft:" + pairs[i], Integer.parseInt(pairs[i + 1], 16));
    }

    private static Registry<Enchantment> cachedRegistry;
    private static QolConfig cachedConfig;
    private static String cachedLanguage = "";
    /** Free space in GUI pixels between the text (with its outline) and the inner edge of the slot. */
    private static final float MARGIN = 0.5f;
    /** Widest line in GUI pixels: text and outline stay inside the slot, off thin slot borders of resource packs. */
    private static final float MAX_WIDTH = 16 - 2 * MARGIN;
    /** The first line starts this many pixels below the slot's top edge. */
    private static final int TOP = 2;
    private static Map<ResourceLocation, String> labels = Map.of();

    private BookLabels() { }

    /** Window of a scrolling name: one pixel from each inner edge of the slot. */
    private static final int SCROLL_LEFT = 1;
    private static final int SCROLL_RIGHT = 15;

    /** How labels look now; switched with a key in inventory screens and remembered in client_state.json. */
    public enum Mode {
        COLORED("colored"), WHITE("white"), HIDDEN("hidden");

        final String id;

        Mode(String id) {
            this.id = id;
        }

        static Mode byId(String id) {
            for (Mode mode : values()) if (mode.id.equals(id)) return mode;
            return COLORED;
        }
    }

    private static Mode mode;

    private static Mode mode() {
        if (mode == null) mode = ClientState.bookLabels();
        return mode;
    }

    static String modeId() {
        return mode().id;
    }

    /** Colored → white (gold at max level) → hidden → colored; shows the new mode above the hotbar. */
    static void nextMode() {
        mode = Mode.values()[(mode().ordinal() + 1) % Mode.values().length];
        ClientState.setBookLabels(mode);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "message.nekoroqualityoflife.book_labels",
                net.minecraft.network.chat.Component.translatable("message.nekoroqualityoflife.book_labels." + mode.id)), true);
    }

    /** The enchantment shown now and how long it has been shown in its turn (for scrolling). */
    private record Shown(Holder<Enchantment> holder, long elapsedMs) { }

    /** Draws the name and, as the next line, the level over an enchanted book in a slot. */
    public static void render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        QolConfig config = QolConfig.get();
        if (!config.bookLabels || !stack.is(Items.ENCHANTED_BOOK) || mode() == Mode.HIDDEN) return;
        Shown current = current(stack, config);
        if (current == null) return;
        Holder<Enchantment> shown = current.holder();
        int level = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(shown);
        String label = label(shown, config);

        boolean curse = shown.is(EnchantmentTags.CURSE);
        int color = 0xFF000000 | (curse ? config.bookCurseTextColor
                : level >= shown.value().getMaxLevel() ? config.bookMaxTextColor
                : mode() == Mode.WHITE ? 0xFFFFFF
                : config.bookTextFromCover ? light(color(shown, config)) : config.bookTextColor);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        float top = y + TOP;
        float scale = (float) config.bookLabelScale;
        if (config.bookScroll && !label.isEmpty()) {
            float overflow = overflow(font, label, config);
            if (overflow > 0) scrolling(graphics, font, label, x, y, top, scale, color, config,
                    offset(current.elapsedMs(), overflow, config));
            else line(graphics, font, label, x, top, scale, color, config);
            top += 9 * scale;
        } else {
            for (String line : label.isEmpty() ? new String[0] : label.split("\n")) {
                top += line(graphics, font, line, x, top, scale, color, config);
            }
        }
        if (!curse && (shown.value().getMaxLevel() > 1 || level > 1)) {
            String text = config.bookRomanLevels ? roman(level) : Integer.toString(level);
            line(graphics, font, text, x, top, (float) config.bookLevelScale, color, config);
        }
        pose.popPose();
    }

    /** One line of text, left-aligned or centred in the slot; returns the line's height. */
    private static float line(GuiGraphics graphics, Font font, String text, int x, float top, float scale,
                              int color, QolConfig config) {
        // the width already ends with one empty text pixel, which the outline or shadow fills;
        // the outline also adds one text pixel on the left
        int pad = config.bookOutline ? 1 : 0;
        int width = font.width(text) + pad;
        if (width * scale > MAX_WIDTH) scale = MAX_WIDTH / width;
        float left = config.bookCentered ? x + (16 - width * scale) / 2 : x + MARGIN;
        left = Math.round((left + pad * scale) / scale) * scale;
        draw(graphics, font, text, left, top, scale, color, config);
        return 9 * scale;
    }

    /** A name too long for the slot, moved left by offset pixels and cut at the window's edges. */
    private static void scrolling(GuiGraphics graphics, Font font, String text, int x, int y, float top, float scale,
                                  int color, QolConfig config, float offset) {
        int pad = config.bookOutline ? 1 : 0;
        // the scissor works in screen GUI coordinates, without the pose (slots are drawn translated in screens)
        Matrix4f matrix = graphics.pose().last().pose();
        Vector3f a = matrix.transformPosition(x + SCROLL_LEFT, y, 0, new Vector3f());
        Vector3f b = matrix.transformPosition(x + SCROLL_RIGHT, y + 16, 0, new Vector3f());
        graphics.enableScissor(Math.round(a.x), Math.round(a.y), Math.round(b.x), Math.round(b.y));
        float left = Math.round((x + SCROLL_LEFT + pad * scale - offset) / scale) * scale;
        draw(graphics, font, text, left, top, scale, color, config);
        graphics.disableScissor();
    }

    private static void draw(GuiGraphics graphics, Font font, String text, float left, float top, float scale,
                             int color, QolConfig config) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1);
        text(graphics, font, text, color, config.bookOutline);
        pose.popPose();
    }

    /** How many GUI pixels a scrolling name is wider than its window; 0 or less when it fits in the slot. */
    private static float overflow(Font font, String text, QolConfig config) {
        float width = (font.width(text) + (config.bookOutline ? 1 : 0)) * (float) config.bookLabelScale;
        return width <= MAX_WIDTH ? 0 : width - (SCROLL_RIGHT - SCROLL_LEFT);
    }

    /** Scrolling: a pause at the start, moving left, a pause at the end, then back to the start. */
    private static float offset(long elapsedMs, float overflow, QolConfig config) {
        float moved = (elapsedMs - config.bookScrollPauseMs) / 1000f * (float) config.bookScrollSpeed;
        return Mth.clamp(moved, 0, overflow);
    }

    /** One full scroll of a name (both pauses included), or 0 when the name fits. */
    private static long scrollMs(Font font, String text, QolConfig config) {
        float overflow = overflow(font, text, config);
        if (overflow <= 0) return 0;
        return 2L * config.bookScrollPauseMs + (long) Math.ceil(overflow / config.bookScrollSpeed * 1000);
    }

    /** The cover colour made light enough to read on the black outline (dark colours are brightened, hue kept). */
    private static int light(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int target = 0xE0;
        if (max == 0) return target << 16 | target << 8 | target;
        if (max >= target) return rgb & 0xFFFFFF;
        float f = (float) target / max;
        return Math.min(255, Math.round(r * f)) << 16 | Math.min(255, Math.round(g * f)) << 8 | Math.min(255, Math.round(b * f));
    }

    /** Text with a black outline (readable on any cover), or with the normal shadow. */
    private static void text(GuiGraphics graphics, Font font, String text, int color, boolean outline) {
        if (!outline) {
            graphics.drawString(font, text, 0, 0, color, true);
            return;
        }
        int black = 0xFF000000;
        graphics.drawString(font, text, -1, 0, black, false);
        graphics.drawString(font, text, 1, 0, black, false);
        graphics.drawString(font, text, 0, -1, black, false);
        graphics.drawString(font, text, 0, 1, black, false);
        graphics.drawString(font, text, 0, 0, color, false);
    }

    /** Colour of the book's cover (tint layer 0); -1 leaves the other layer untouched. */
    public static int tint(ItemStack stack, int layer) {
        if (layer != 0) return -1;
        QolConfig config = QolConfig.get();
        if (!config.bookColors) return 0xFF000000 | VANILLA_COVER;
        Shown shown = current(stack, config);
        return 0xFF000000 | (shown == null ? VANILLA_COVER : color(shown.holder(), config));
    }

    /**
     * The enchantment shown now: the stored ones in turn, curses last. Each stays for switch_seconds, or while its
     * name scrolls once when that takes longer.
     */
    private static Shown current(ItemStack stack, QolConfig config) {
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored == null || stored.isEmpty()) return null;
        List<Holder<Enchantment>> list = new ArrayList<>(stored.keySet());
        long now = Util.getMillis();
        Font font = Minecraft.getInstance().font;
        if (list.size() == 1) {
            Holder<Enchantment> only = list.get(0);
            long cycle = config.bookScroll ? scrollMs(font, label(only, config), config) : 0;
            return new Shown(only, cycle > 0 ? now % cycle : 0);
        }
        list.sort(Comparator.<Holder<Enchantment>>comparingInt(h -> h.is(EnchantmentTags.CURSE) ? 1 : 0)
                .thenComparing(h -> id(h) == null ? "" : id(h).toString()));
        long step = Math.max(200, config.bookCycleMs);
        long[] times = new long[list.size()];
        long total = 0;
        for (int i = 0; i < times.length; i++) {
            times[i] = config.bookScroll ? Math.max(step, scrollMs(font, label(list.get(i), config), config)) : step;
            total += times[i];
        }
        long t = now % total;
        for (int i = 0; i < times.length; i++) {
            if (t < times[i]) return new Shown(list.get(i), t);
            t -= times[i];
        }
        return new Shown(list.get(0), 0);
    }

    private static ResourceLocation id(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(ResourceKey::location).orElse(null);
    }

    private static int color(Holder<Enchantment> holder, QolConfig config) {
        ResourceLocation id = id(holder);
        String key = id == null ? "" : id.toString();
        Integer own = config.bookColorOverrides.get(key);
        if (own != null) return own;
        if (holder.is(EnchantmentTags.CURSE)) return config.bookCurseColor;
        Integer known = DEFAULT_COLORS.get(key);
        if (known != null) return known;
        // other mods' enchantments: a steady color from the id
        float hue = ((key.hashCode() * 0.618034f) % 1f + 1f) % 1f;
        return Mth.hsvToRgb(hue, 0.65f, 0.95f) & 0xFFFFFF;
    }

    private static String label(Holder<Enchantment> holder, QolConfig config) {
        ResourceLocation id = id(holder);
        if (id == null) return "";
        String own = config.bookLabelOverrides.get(id.toString());
        if (own != null) return cased(own.replace("|", config.bookScroll ? " " : "\n"), config);
        if (holder.is(EnchantmentTags.CURSE)) return cased(config.bookCurseLabel, config);
        rebuild(config);
        String label = labels.get(id);
        return label != null ? label : build(holder, config);
    }

    /** Labels for every enchantment in the game, built again when the world, config or language changes. */
    private static void rebuild(QolConfig config) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        Registry<Enchantment> registry = minecraft.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        String language = minecraft.getLanguageManager().getSelected();
        if (registry == cachedRegistry && config == cachedConfig && language.equals(cachedLanguage)) return;
        Map<ResourceLocation, String> built = new HashMap<>();
        for (Holder.Reference<Enchantment> holder : registry.holders().toList()) {
            built.put(holder.key().location(), build(holder, config));
        }
        labels = Map.copyOf(built);
        cachedRegistry = registry;
        cachedConfig = config;
        cachedLanguage = language;
    }

    /**
     * The words of the enchantment's name (in the game's language) or of its id. Two lines: first and last word
     * (Fire / Aspect); a single word stays in one line. One line: initials and the last word (F.Aspect).
     * Each line holds as many letters as fit over the slot, and never more than "letters" when that is set.
     */
    private static String build(Holder<Enchantment> holder, QolConfig config) {
        if (config.bookScroll) return cased(fullName(holder, config), config);
        Font font = Minecraft.getInstance().font;
        int maxWidth = (int) Math.floor(MAX_WIDTH / config.bookLabelScale) - (config.bookOutline ? 1 : 0);
        int letters = config.bookLetters > 0 ? config.bookLetters : Integer.MAX_VALUE;
        List<String> words = new ArrayList<>();
        if (config.bookFromName) {
            for (String word : holder.value().description().getString().split("\\s+")) {
                if (!word.isEmpty() && !SMALL_WORDS.contains(word.toLowerCase(java.util.Locale.ROOT))) words.add(capital(word));
            }
        }
        if (words.isEmpty()) {
            String path = holder.unwrapKey().map(k -> k.location().getPath()).orElse("?");
            for (String word : path.substring(path.lastIndexOf('/') + 1).split("[_\\-]")) {
                if (!word.isEmpty() && !SMALL_WORDS.contains(word)) words.add(capital(word));
            }
            if (words.isEmpty()) words.add(capital(path));
        }
        words.replaceAll(word -> cased(word, config));
        String main = words.get(words.size() - 1);
        if (words.size() >= 2) {
            if (config.bookTwoLines) return fit(font, words.get(0), letters, maxWidth) + "\n" + fit(font, main, letters, maxWidth);
            StringBuilder prefix = new StringBuilder();
            for (int i = 0; i < words.size() - 1; i++) prefix.appendCodePoint(words.get(i).codePointAt(0)).append('.');
            return prefix + fit(font, main, letters, maxWidth - font.width(prefix.toString()));
        }
        // a single word stays in one line and is cut at the slot's edge
        return fit(font, main, letters, maxWidth);
    }

    /** The whole name in one line (for scrolling): the name in the game's language, or the id's words. */
    private static String fullName(Holder<Enchantment> holder, QolConfig config) {
        if (config.bookFromName) {
            String name = holder.value().description().getString().trim();
            if (!name.isEmpty()) return name;
        }
        String path = holder.unwrapKey().map(k -> k.location().getPath()).orElse("?");
        List<String> words = new ArrayList<>();
        for (String word : path.substring(path.lastIndexOf('/') + 1).split("[_\\-]")) {
            if (!word.isEmpty()) words.add(capital(word));
        }
        return words.isEmpty() ? capital(path) : String.join(" ", words);
    }

    /** The longest start of the word that fits the width and the letter limit. */
    private static String fit(Font font, String word, int letters, int maxWidth) {
        int end = 0;
        int count = 0;
        while (end < word.length() && count < letters) {
            int next = word.offsetByCodePoints(end, 1);
            if (count > 0 && font.width(word.substring(0, next)) > maxWidth) break;
            end = next;
            count++;
        }
        return word.substring(0, end);
    }

    private static String cased(String text, QolConfig config) {
        return config.bookUppercase ? text.toUpperCase(java.util.Locale.ROOT) : text;
    }

    private static String capital(String word) {
        if (word.isEmpty()) return word;
        int first = word.offsetByCodePoints(0, 1);
        return word.substring(0, first).toUpperCase(java.util.Locale.ROOT) + word.substring(first);
    }

    private static String roman(int number) {
        if (number <= 0 || number > 3999) return Integer.toString(number);
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                out.append(symbols[i]);
                number -= values[i];
            }
        }
        return out.toString();
    }
}
