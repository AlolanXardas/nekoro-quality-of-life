package dev.xardas.nekoroqol.mixin.client;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.xardas.nekoroqol.client.BookLabels;

/** The enchanted book's grey cover (its model's layer 0) is coloured by its enchantment. */
@Mixin(ItemColors.class)
public abstract class ItemColorsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void nekoroQol$bookColors(BlockColors blockColors, CallbackInfoReturnable<ItemColors> cir) {
        cir.getReturnValue().register(BookLabels::tint, Items.ENCHANTED_BOOK);
    }
}
