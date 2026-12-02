package dev.xardas.nekoroqol.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.xardas.nekoroqol.client.Zoom;

/** Zoom: the world's field of view (not the hand's, which is drawn with useFovSetting = false). */
@Mixin(GameRenderer.class)
public abstract class GameRendererZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void nekoroQol$zoom(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
        if (!useFovSetting) return;
        double multiplier = Zoom.fovMultiplier(partialTick);
        if (multiplier != 1) cir.setReturnValue(cir.getReturnValue() * multiplier);
    }
}
