package dev.xardas.nekoroqol.client;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

import dev.xardas.nekoroqol.QolConfig;

/**
 * Short tooltips: without Shift, the mod's name and lines with the configured translation keys are hidden, and one
 * "Hold Shift for more" line says so. NeoForge filters the finished tooltip just before it is drawn (after every mod
 * added its lines, e.g. Jade's mod name); Fabric filters at the end of the tooltip callback.
 */
public final class ShiftTooltips {
    private ShiftTooltips() { }

    /** Whether lines should be hidden now. */
    public static boolean active() {
        return QolConfig.get().shiftForMore && !Screen.hasShiftDown();
    }

    /**
     * Whether this line (not the item name) is hidden without Shift: the mod's name, the blue creative tab names the
     * creative inventory adds (creative mode only), and lines with a translation key from shift_only ("*" = any text).
     */
    public static boolean hidden(FormattedText line, String modName) {
        if (!(line instanceof Component component)) return false;
        String text = component.getString();
        if (!modName.isEmpty() && text.equals(modName)) return true;
        // the same hint from another mod (Nekoro Vitals): removed here, one hint is added at the end
        if (text.equals(hint().getString())) return true;
        if (isTabName(component, text)) return true;
        String key = key(component);
        if (key == null) return false;
        for (String pattern : QolConfig.get().shiftOnly) {
            if (matches(key, pattern)) return true;
        }
        return false;
    }

    private static boolean isTabName(Component component, String text) {
        TextColor color = component.getStyle().getColor();
        if (color == null || !color.equals(TextColor.fromLegacyFormat(ChatFormatting.BLUE))) return false;
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getDisplayName().getString().equals(text)) return true;
        }
        return false;
    }

    /** "*" stands for any text, anywhere in the pattern. */
    static boolean matches(String key, String pattern) {
        String[] parts = pattern.split("\\*", -1);
        if (parts.length == 1) return key.equals(pattern);
        if (!key.startsWith(parts[0])) return false;
        int at = parts[0].length();
        for (int i = 1; i < parts.length - 1; i++) {
            int found = key.indexOf(parts[i], at);
            if (found < 0) return false;
            at = found + parts[i].length();
        }
        String last = parts[parts.length - 1];
        return key.length() - last.length() >= at && key.endsWith(last);
    }

    /** The translation key of a line, also when it is wrapped in an empty or literal parent. */
    private static String key(Component component) {
        if (component.getContents() instanceof TranslatableContents translatable) return translatable.getKey();
        for (Component sibling : component.getSiblings()) {
            if (sibling.getContents() instanceof TranslatableContents translatable) return translatable.getKey();
        }
        return null;
    }

    public static Component hint() {
        return Component.translatable("tooltip.nekoroqualityoflife.shift_for_more").withStyle(ChatFormatting.DARK_GRAY);
    }

    /** Fabric: filters a tooltip's lines in place. */
    public static void apply(ItemStack stack, List<Component> lines) {
        if (!active() || lines.size() < 2) return;
        String modName = ClientPlatform.INSTANCE.modName(stack);
        boolean removed = lines.subList(1, lines.size()).removeIf(line -> hidden(line, modName));
        if (removed) lines.add(hint());
    }
}
