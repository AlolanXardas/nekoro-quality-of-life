package dev.xardas.nekoroqol.client;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import dev.xardas.nekoroqol.Platform;
import dev.xardas.nekoroqol.mixin.client.AbstractContainerScreenAccessor;

/**
 * A dot at the top right of the player in the survival inventory that opens the Nekoro settings screen. Nekoro mods
 * stack their dots in a fixed order from the same first place (68, 10), 7 pixels apart: Nekoro RPG, Nekoro Vitals,
 * Nekoro Rewards, then this one last.
 */
public final class SettingsDot {
    private static final int COLOR = 0xFFB0B0C8;
    private static int index = -1;

    private SettingsDot() { }

    private static int index() {
        if (index < 0) {
            index = 0;
            for (String id : List.of("nekororpg", "nekorovitals", "nekororewards")) if (Platform.INSTANCE.isModLoaded(id)) index++;
        }
        return index;
    }

    private static int[] place(Screen screen) {
        if (!(screen instanceof InventoryScreen inv)) return null;
        AbstractContainerScreenAccessor box = (AbstractContainerScreenAccessor) inv;
        return new int[] {box.nekoroQol$leftPos() + 68, box.nekoroQol$topPos() + 10 + index() * 7};
    }

    public static void render(Screen screen, GuiGraphics g, int mouseX, int mouseY) {
        int[] p = place(screen);
        if (p == null) return;
        int x = p[0], y = p[1];
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 5, y + 5, 0xFF202020);
        g.fill(x + 1, y + 1, x + 4, y + 4, COLOR);
        g.pose().popPose();
        if (over(x, y, mouseX, mouseY)) {
            g.renderComponentTooltip(Minecraft.getInstance().font,
                    List.of(Component.translatable("nekoroqualityoflife.settings.dot").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
    }

    /** True when the click opened the settings screen. */
    public static boolean click(Screen screen, double mouseX, double mouseY, int button) {
        int[] p = place(screen);
        if (p == null || button != 0 || !over(p[0], p[1], mouseX, mouseY)) return false;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        mc.setScreen(new SettingsScreen(screen));
        return true;
    }

    private static boolean over(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x - 1 && mouseX <= x + 5 && mouseY >= y - 1 && mouseY <= y + 5;
    }
}
