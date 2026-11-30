package dev.xardas.nekoroqol.mixin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.xardas.nekoroqol.client.BookLabels;

/** Enchanted book labels, drawn with the other slot decorations (stack count, durability bar). */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsBookMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void nekoroQol$bookLabel(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (!stack.isEmpty()) BookLabels.render((GuiGraphics) (Object) this, font, stack, x, y);
    }
}
