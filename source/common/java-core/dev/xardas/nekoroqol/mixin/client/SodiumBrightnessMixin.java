package dev.xardas.nekoroqol.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

import dev.xardas.nekoroqol.QolConfig;

/**
 * Sodium replaces the Video Settings screen with its own, whose Brightness slider stops at 100%. Its slider reads and
 * writes the same game option as the vanilla one, so only its upper end is raised to brightness_max.
 * Skipped when Sodium is not installed.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gui.SodiumConfigBuilder")
public abstract class SodiumBrightnessMixin {
    @ModifyArg(method = "buildGeneralPage",
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=options.gamma")),
            at = @At(value = "INVOKE", ordinal = 0, remap = false,
                    target = "Lnet/caffeinemc/mods/sodium/api/config/structure/IntegerOptionBuilder;setRange(III)Lnet/caffeinemc/mods/sodium/api/config/structure/IntegerOptionBuilder;"),
            index = 1, remap = false, require = 0)
    private int nekoroQol$longerBrightness(int max) {
        int configured = QolConfig.get().brightnessMax;
        return max == 100 && configured > 100 ? configured : max;
    }
}
