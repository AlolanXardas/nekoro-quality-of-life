package dev.xardas.nekoroqol.client;

import dev.xardas.nekorolibrary.client.FlatButton;
import dev.xardas.nekorolibrary.client.NekoroMenu;
import dev.xardas.nekorolibrary.client.NekoroMenus;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.xardas.nekoroqol.NekoroQol;
import dev.xardas.nekoroqol.Platform;
import dev.xardas.nekoroqol.QolConfig;

/**
 * Switches of the Nekoro mods in one place (the Settings menu of the Nekoro frame), opened by the settings dot. Grouped by kind (movement,
 * inventory, view), not by mod; each switch
 * a square icon button whose tooltip says what it is and whether it is on. Switches from client.json are written
 * back into that file.
 */
public final class SettingsScreen extends NekoroMenu implements NekoroMenu.Root {
    private static final int SIZE = 20, STEP = 22, COLUMNS = 9, LABEL_H = 12, ROW_GAP = 10;

    /** One switch: name (for the tooltip), icon, whether it is on (null for switches with more states), and what a click does. */
    private record Switch(String key, ItemStack icon, BooleanSupplier on, Supplier<Component> state, Runnable click) { }

    private record Row(Component name, List<Switch> switches) { }

    private final List<Row> rows = new ArrayList<>();
    private final List<FlatButton> buttons = new ArrayList<>();
    private final List<Switch> buttonSwitches = new ArrayList<>();
    /** Each button's place in the content, before scrolling. */
    private final List<int[]> places = new ArrayList<>();

    public SettingsScreen(Screen parent) {
        super(Component.translatable("nekoroqualityoflife.settings.title"), "settings", parent);
    }


    @Override
    protected Component header() {
        return Component.translatable("nekoroqualityoflife.settings.header");
    }

    private static int rowHeight(Row row) {
        return LABEL_H + Math.max(1, (row.switches().size() + COLUMNS - 1) / COLUMNS) * STEP + ROW_GAP;
    }

    private int columns() {
        return Math.max(1, Math.min(COLUMNS, (contentWidth() + 2) / STEP));
    }

    @Override
    protected int contentHeight() {
        int h = 0;
        for (Row row : rows) h += LABEL_H + Math.max(1, (row.switches().size() + columns() - 1) / columns()) * STEP + ROW_GAP;
        return h - ROW_GAP;
    }

    @Override
    protected void initMenu() {
        rows.clear();
        buttons.clear();
        buttonSwitches.clear();
        places.clear();
        // grouped by what they are about, not by mod: other Nekoro mods add their switches to these groups
        List<Switch> inventory = new ArrayList<>(inventorySwitches());
        inventory.addAll(vitalsSwitches());
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.movement"), movementSwitches()));
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.inventory"), inventory));
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.view"), viewSwitches()));

        int cols = columns(), y = 0;
        for (Row row : rows) {
            for (int i = 0; i < row.switches().size(); i++) {
                Switch s = row.switches().get(i);
                int x = (i % cols) * STEP, by = y + LABEL_H + (i / cols) * STEP;
                FlatButton button = addRenderableWidget(FlatButton.icon(0, 0, SIZE, s.icon(), tooltip(s), b -> {
                    s.click().run();
                    refresh();
                }));
                buttons.add(button);
                buttonSwitches.add(s);
                places.add(new int[]{x, by});
            }
            y += LABEL_H + Math.max(1, (row.switches().size() + cols - 1) / cols) * STEP + ROW_GAP;
        }
        scrolled();
        refresh();
    }

    /** Buttons follow the scrolled content; those outside it are hidden. */
    @Override
    protected void scrolled() {
        for (int i = 0; i < buttons.size(); i++) {
            FlatButton b = buttons.get(i);
            int y = contentTop() + places.get(i)[1] - scroll;
            b.setX(contentLeft() + places.get(i)[0]);
            b.setY(y);
            b.visible = y >= contentTop() - 2 && y + SIZE <= contentBottom() + 2;
        }
    }

    /** Tooltips and green frames after a click. */
    private void refresh() {
        for (int i = 0; i < buttons.size(); i++) {
            Switch s = buttonSwitches.get(i);
            buttons.get(i).setText(tooltip(s));
            buttons.get(i).setIconFrame(s.on() != null && s.on().getAsBoolean() ? 0xFF55FF55 : 0);
        }
    }

    private static Component tooltip(Switch s) {
        Component state = s.state() != null ? s.state().get()
                : s.on().getAsBoolean() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        return Component.translatable("nekoroqualityoflife.settings." + s.key(), state);
    }

    @Override
    protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cols = columns(), y = contentTop() - scroll;
        for (Row row : rows) {
            g.drawString(font, row.name(), contentLeft(), y, 0xC0C0C0);
            y += LABEL_H + Math.max(1, (row.switches().size() + cols - 1) / cols) * STEP + ROW_GAP;
        }
    }

    // --- the switches ---

    private static List<Switch> movementSwitches() {
        List<Switch> out = new ArrayList<>();
        out.add(new Switch("auto_walk", new ItemStack(Items.LEATHER_BOOTS), QolClient::autoWalking, null,
                QolClient::toggleAutoWalk));
        out.add(new Switch("lock_rotation", new ItemStack(Items.COMPASS), () -> QolClient.rotationLocked, null,
                QolClient::toggleRotationLock));
        out.add(config("faster_ladders", Items.LADDER, null, "faster_ladders", () -> QolConfig.get().fasterLadders));
        out.add(config("no_creative_drift", Items.FEATHER, null, "no_creative_drift", () -> QolConfig.get().noCreativeDrift));
        return out;
    }

    private static List<Switch> inventorySwitches() {
        List<Switch> out = new ArrayList<>();
        out.add(new Switch("book_labels", labelBook(), null,
                () -> Component.translatable("message.nekoroqualityoflife.book_labels." + BookLabels.modeId()),
                BookLabels::nextMode));
        out.add(config("sort_button", Items.HOPPER, "inventory", "sort_button", () -> QolConfig.get().sortButton));
        out.add(config("transfer_buttons", Items.CHEST, "inventory", "transfer_buttons", () -> QolConfig.get().transferButtons));
        // which inventory dots the Nekoro menus show (user, 2026-12-03)
        out.add(new Switch("menu_dots", new ItemStack(Items.AMETHYST_SHARD), null,
                () -> Component.translatable("nekoroqualityoflife.settings.menu_dots." + NekoroMenus.dotMode()),
                () -> NekoroMenus.setDotMode(NekoroMenus.nextDotMode())));
        return out;
    }

    /** An enchanted book with one enchantment, so the switch shows the book labels as they look now (user, 2026-12-03). */
    private static ItemStack labelBook() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return new ItemStack(Items.ENCHANTED_BOOK);
        var mending = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .get(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        if (mending.isEmpty()) return new ItemStack(Items.ENCHANTED_BOOK);
        return net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(mending.get(), 1));
    }

    private static List<Switch> viewSwitches() {
        List<Switch> out = new ArrayList<>();
        out.add(config("zoom", Items.SPYGLASS, "zoom", "enabled", () -> QolConfig.get().zoom));
        out.add(config("hide_advancements", Items.KNOWLEDGE_BOOK, "toasts", "hide_advancements", () -> QolConfig.get().hideAdvancements));
        return out;
    }

    /** A switch kept in client.json. */
    private static Switch config(String key, net.minecraft.world.item.Item icon, String section, String jsonKey, BooleanSupplier on) {
        return new Switch(key, new ItemStack(icon), on, null, () -> {
            if (ConfigText.setBool(QolConfig.dir().resolve("client.json"), section, jsonKey, !on.getAsBoolean())) QolConfig.load();
        });
    }

    /** Nekoro Vitals' switches, through its small client API (neither mod needs the other). */
    private static List<Switch> vitalsSwitches() {
        List<Switch> out = new ArrayList<>();
        if (!Platform.INSTANCE.isModLoaded("nekorovitals")) return out;
        try {
            Class<?> api = Class.forName("dev.xardas.nekorovitals.api.VitalsClientApi", true, SettingsScreen.class.getClassLoader());
            Method get = api.getMethod("foodFrames");
            Method set = api.getMethod("setFoodFrames", boolean.class);
            BooleanSupplier on = () -> {
                try {
                    return (Boolean) get.invoke(null);
                } catch (Exception e) {
                    return false;
                }
            };
            out.add(new Switch("food_frames", new ItemStack(Items.BREAD), on, null, () -> {
                try {
                    set.invoke(null, !on.getAsBoolean());
                } catch (Exception e) {
                    NekoroQol.LOGGER.warn("Could not switch Nekoro Vitals' food frames", e);
                }
            }));
        } catch (Exception e) {
            // an older Nekoro Vitals without the API
        }
        return out;
    }
}
