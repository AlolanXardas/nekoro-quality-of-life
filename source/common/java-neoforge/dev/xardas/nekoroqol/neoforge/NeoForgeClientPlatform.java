package dev.xardas.nekoroqol.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import dev.xardas.nekoroqol.client.ClientPlatform;

public final class NeoForgeClientPlatform implements ClientPlatform {
    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    @Override
    public boolean serverHas(CustomPacketPayload.Type<?> type) {
        var connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(type);
    }

    @Override
    public InputConstants.Key boundKey(KeyMapping key) {
        return key.getKey();
    }

    @Override
    public boolean modifierConflict(KeyMapping key, KeyMapping other) {
        return other.hasKeyModifierConflict(key);
    }

    @Override
    public String modName(ItemStack stack) {
        return modNameOf(stack);
    }

    static String modNameOf(ItemStack stack) {
        String id = stack.getItem().getCreatorModId(stack);
        if (id == null) return "";
        return ModList.get().getModContainerById(id).map(c -> c.getModInfo().getDisplayName()).orElse(id);
    }
}
