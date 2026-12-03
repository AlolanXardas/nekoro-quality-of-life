package dev.xardas.nekoroqol.client;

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
 * Switches of the Nekoro mods in one place, opened by the settings dot in the inventory. Grouped by kind (movement,
 * inventory, view), not by mod; each switch
 * a square icon button whose tooltip says what it is and whether it is on. Switches from client.json are written
 * back into that file.
 */
public final class SettingsScreen extends Screen {
    private static final int SIZE = 20, STEP = 22, COLUMNS = 9, LABEL_H = 12, ROW_GAP = 10, TOP = 30;

    /** One switch: name (for the tooltip), icon, whether it is on (null for switches with more states), and what a click does. */
    private record Switch(String key, ItemStack icon, BooleanSupplier on, Supplier<Component> state, Runnable click) { }

    private record Row(Component name, List<Switch> switches) { }

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private final List<FlatButton> buttons = new ArrayList<>();
    private final List<Switch> buttonSwitches = new ArrayList<>();

    SettingsScreen(Screen parent) {
        super(Component.translatable("nekoroqualityoflife.settings.title"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** Each mod's name above its switches, like the headings of the other Nekoro screens. */
    private int contentWidth() {
        return COLUMNS * STEP - 2;
    }

    private static int rowHeight(Row row) {
        return LABEL_H + Math.max(1, (row.switches().size() + COLUMNS - 1) / COLUMNS) * STEP + ROW_GAP;
    }

    private int left() {
        return (width - contentWidth()) / 2;
    }

    @Override
    protected void init() {
        rows.clear();
        buttons.clear();
        buttonSwitches.clear();
        // grouped by what they are about, not by mod: other Nekoro mods add their switches to these groups
        List<Switch> inventory = new ArrayList<>(inventorySwitches());
        inventory.addAll(vitalsSwitches());
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.movement"), movementSwitches()));
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.inventory"), inventory));
        rows.add(new Row(Component.translatable("nekoroqualityoflife.settings.row.view"), viewSwitches()));

        int right = left() + contentWidth();
        addRenderableWidget(FlatButton.symbol(FlatButton.fromRight(right, 0, SIZE), 4, SIZE, "X",
                Component.translatable("nekoroqualityoflife.settings.close"), b -> onClose()));

        int y = TOP;
        for (Row row : rows) {
            for (int i = 0; i < row.switches().size(); i++) {
                Switch s = row.switches().get(i);
                int x = left() + (i % COLUMNS) * STEP;
                int by = y + LABEL_H + (i / COLUMNS) * STEP;
                FlatButton button = addRenderableWidget(FlatButton.icon(x, by, SIZE, s.icon(), tooltip(s), b -> {
                    s.click().run();
                    refresh();
                }));
                buttons.add(button);
                buttonSwitches.add(s);
            }
            y += rowHeight(row);
        }
        refresh();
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
        int y = TOP;
        for (Row row : rows) {
            g.drawString(font, row.name(), left(), y, 0xC0C0C0);
            y += rowHeight(row);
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
        out.add(new Switch("book_labels", new ItemStack(Items.ENCHANTED_BOOK), null,
                () -> Component.translatable("message.nekoroqualityoflife.book_labels." + BookLabels.modeId()),
                BookLabels::nextMode));
        out.add(config("sort_button", Items.HOPPER, "inventory", "sort_button", () -> QolConfig.get().sortButton));
        out.add(config("transfer_buttons", Items.CHEST, "inventory", "transfer_buttons", () -> QolConfig.get().transferButtons));
        return out;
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
