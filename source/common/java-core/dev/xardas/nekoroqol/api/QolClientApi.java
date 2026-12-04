package dev.xardas.nekoroqol.api;

import dev.xardas.nekorolibrary.client.NekoroMenus;

import net.minecraft.client.gui.screens.Screen;

import dev.xardas.nekoroqol.client.SettingsScreen;

/** Client side only: for the menus of other Nekoro mods (found by name through reflection). Keep the names stable. */
public final class QolClientApi {
    private QolClientApi() { }

    /** The Settings menu; Escape goes back to parent. */
    public static Screen menu(Screen parent) {
        return new SettingsScreen(parent);
    }

    /** Adds this mod's menu to the Nekoro menus (Nekoro Library); called from the client setup. */
    public static void register() {
        NekoroMenus.register(NekoroMenus.Menu.of("settings", 90, QolClientApi::menu));
    }
}
