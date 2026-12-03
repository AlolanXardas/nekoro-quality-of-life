package dev.xardas.nekoroqol.neoforge;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.bus.api.EventPriority;

import dev.xardas.nekoroqol.client.CleanTooltips;
import dev.xardas.nekoroqol.client.ShiftTooltips;
import dev.xardas.nekoroqol.client.ControlsScreen;
import dev.xardas.nekoroqol.client.DebugScreen;
import dev.xardas.nekoroqol.client.InventoryButtons;
import dev.xardas.nekoroqol.client.InventoryMouse;
import dev.xardas.nekoroqol.client.QolClient;

/** NeoForge client events, connected to the shared client code. */
public final class NeoForgeClient {
    private NeoForgeClient() { }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> QolClient.keyMappings().forEach(event::register));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> QolClient.onTick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> QolClient.onLogin());
        bus.addListener((ItemTooltipEvent event) -> CleanTooltips.onTooltip(event.getItemStack(), event.getToolTip(), event.getFlags()));
        // the finished tooltip, after every mod (Jade adds the mod name at the lowest priority of ItemTooltipEvent)
        bus.addListener(EventPriority.LOWEST, (RenderTooltipEvent.GatherComponents event) -> {
            if (!ShiftTooltips.active() || event.getItemStack().isEmpty()) return;
            var elements = event.getTooltipElements();
            if (elements.size() < 2) return;
            String modName = NeoForgeClientPlatform.modNameOf(event.getItemStack());
            boolean removed = elements.subList(1, elements.size())
                    .removeIf(e -> e.left().map(text -> ShiftTooltips.hidden(text, modName)).orElse(false));
            if (removed) elements.add(com.mojang.datafixers.util.Either.left(ShiftTooltips.hint()));
        });
        // last, so lines other mods add are already there
        bus.addListener(EventPriority.LOWEST, (CustomizeGuiOverlayEvent.DebugText event) -> {
            DebugScreen.edit(event.getLeft(), true);
            DebugScreen.edit(event.getRight(), false);
        });
        bus.addListener((ScreenEvent.Init.Pre event) -> QolClient.onScreenInitPre(event.getScreen()));
        bus.addListener((ScreenEvent.Init.Post event) -> {
            QolClient.recipeBookButtons(event.getScreen(), event.getListenersList()).forEach(event::removeListener);
            InventoryButtons.create(event.getScreen()).forEach(event::addListener);
        });
        bus.addListener((ScreenEvent.Opening event) -> event.setNewScreen(ControlsScreen.replace(event.getCurrentScreen(), event.getNewScreen())));
        bus.addListener((ScreenEvent.MouseScrolled.Pre event) -> {
            if (InventoryMouse.onScroll(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.Render.Post event) -> dev.xardas.nekoroqol.client.SettingsDot.render(event.getScreen(),
                event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (dev.xardas.nekoroqol.client.SettingsDot.click(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) {
                event.setCanceled(true);
            }
        });
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (InventoryMouse.onPress(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseDragged.Pre event) ->
                InventoryMouse.onDrag(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getMouseButton()));
        bus.addListener((ScreenEvent.MouseButtonReleased.Pre event) -> InventoryMouse.onRelease());
        // Post: only keys the screen did not use (so typing in a search box never switches anything)
        bus.addListener((ScreenEvent.KeyPressed.Post event) ->
                QolClient.onScreenKey(event.getScreen(), event.getKeyCode(), event.getScanCode()));
    }
}
