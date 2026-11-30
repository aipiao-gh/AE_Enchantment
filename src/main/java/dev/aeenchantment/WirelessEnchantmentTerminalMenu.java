package dev.aeenchantment;

import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.slot.RestrictedInputSlot;
import de.mari_023.ae2wtlib.api.gui.AE2wtlibSlotSemantics;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

final class WirelessEnchantmentTerminalMenu extends EnchantmentTerminalMenu {
    private static final ResourceLocation ID = AEEnchantment.id("wireless_enchantment_terminal");
    // WTLib needs the menu type while registering its data components, before the menu registry fires.
    static final MenuType<WirelessEnchantmentTerminalMenu> TYPE = MenuTypeBuilder
            .create(WirelessEnchantmentTerminalMenu::new, WTMenuHost.class).buildUnregistered(ID);

    private final WTMenuHost wirelessHost;

    private WirelessEnchantmentTerminalMenu(MenuType<WirelessEnchantmentTerminalMenu> type, int id,
            Inventory inventory, WTMenuHost host) {
        super(type, id, inventory, host);
        wirelessHost = host;

        addSlot(new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.QE_SINGULARITY,
                host.getSubInventory(WTMenuHost.INV_SINGULARITY), 0), AE2wtlibSlotSemantics.SINGULARITY);
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> event.register(Registries.MENU, ID, () -> TYPE));
    }

    WTMenuHost wirelessHost() {
        return wirelessHost;
    }
}
