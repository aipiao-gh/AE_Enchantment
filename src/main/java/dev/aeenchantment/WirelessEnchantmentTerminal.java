package dev.aeenchantment;

import appeng.api.features.GridLinkables;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.powersink.PoweredItemCapabilities;
import appeng.menu.locator.ItemMenuHostLocator;
import de.mari_023.ae2wtlib.api.gui.Icon;
import de.mari_023.ae2wtlib.api.registration.AddTerminalEvent;
import de.mari_023.ae2wtlib.api.terminal.ItemWT;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class WirelessEnchantmentTerminal extends ItemWT {
    private static final String ITEM_NAME = "wireless_enchantment_terminal";

    static void register(IEventBus modBus, DeferredRegister.Items items) {
        var item = items.register(ITEM_NAME, WirelessEnchantmentTerminal::new);
        WirelessEnchantmentTerminalMenu.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            GridLinkables.register(item.get(), LINKABLE_HANDLER);
            Upgrades.add(AEItems.ENERGY_CARD, item.get(), 2);
        }));
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new PoweredItemCapabilities(stack, item.get()), item.get()));
        AddTerminalEvent.register(event -> event.builder("aeenchantment_enchantment",
                (terminal, player, locator, returnToMenu) -> new WTMenuHost(terminal, player, locator, returnToMenu) {},
                WirelessEnchantmentTerminalMenu.TYPE, item.get(),
                new Icon(0, 0, 16, 16,
                        new Icon.Texture(AEEnchantment.id("textures/item/" + ITEM_NAME + ".png"), 16, 16)))
                .hotkeyName(ITEM_NAME)
                .addTerminal());
    }

    @Override
    public MenuType<?> getMenuType(ItemMenuHostLocator locator, Player player) {
        return WirelessEnchantmentTerminalMenu.TYPE;
    }

}
