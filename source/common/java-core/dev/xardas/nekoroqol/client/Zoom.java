package dev.xardas.nekoroqol.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import dev.xardas.nekoroqol.QolConfig;

/** Zoom while a key is held: smaller field of view, slower mouse, the mouse wheel zooms further in or out. */
public final class Zoom {
    private static boolean held;
    /** How many times closer, now and one tick ago (1 = no zoom). */
    private static double current = 1, previous = 1;
    private static double target;
    private static boolean smoothBefore;

    private Zoom() { }

    static void tick(Minecraft mc, KeyMapping key) {
        QolConfig cfg = QolConfig.get();
        boolean down = cfg.zoom && key.isDown() && mc.screen == null;
        if (down && !held) {
            target = cfg.zoomFactor;
            smoothBefore = mc.options.smoothCamera;
            if (cfg.zoomSmoothCamera) mc.options.smoothCamera = true;
        } else if (!down && held) {
            mc.options.smoothCamera = smoothBefore;
        }
        held = down;
        previous = current;
        double goal = held ? target : 1;
        current = Math.abs(goal - current) < 0.01 ? goal : current + (goal - current) * 0.5;
    }

    /** The field of view multiplied by this (1 without zoom). */
    public static double fovMultiplier(float partialTick) {
        if (current == 1 && previous == 1) return 1;
        return 1 / Mth.lerp(partialTick, previous, current);
    }

    /** Mouse turning multiplied by this, so aiming stays steady when zoomed in. */
    public static double turnMultiplier() {
        return 1 / current;
    }

    /** The mouse wheel while zooming: closer or farther instead of changing the hotbar slot. */
    public static boolean onScroll(double amount) {
        if (!held || amount == 0 || !QolConfig.get().zoomScroll) return false;
        target = Mth.clamp(target * (amount > 0 ? 1.25 : 0.8), 1.5, 50);
        return true;
    }
}
