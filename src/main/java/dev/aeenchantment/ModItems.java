package dev.aeenchantment;

import appeng.items.parts.PartItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AEEnchantment.ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AEEnchantment.ID);

    static final DeferredItem<PartItem<EnchantmentTerminalPart>> TERMINAL = ITEMS.registerItem("enchantment_terminal",
            properties -> new PartItem<>(properties, EnchantmentTerminalPart.class, EnchantmentTerminalPart::new));
    static final DeferredItem<Item> IMBUED_CRYSTAL = ITEMS.registerSimpleItem("imbued_crystal");
    static final DeferredItem<BucketItem> EXPERIENCE_BUCKET = ITEMS.registerItem("experience_bucket",
            properties -> new BucketItem(ModFluids.EXPERIENCE.get(), properties.stacksTo(1).craftRemainder(Items.BUCKET)));

    static {
        ITEMS.registerSimpleItem("imbued_crystal_dust");
        ITEMS.registerSimpleItem("imbued_processor_press");
        ITEMS.registerSimpleItem("printed_imbued_processor");
        ITEMS.registerSimpleItem("imbued_processor");
        ITEMS.registerSimpleBlockItem(ModBlocks.ENCHANTER);
        ITEMS.registerSimpleBlockItem(ModBlocks.EXPERIENCE_RESERVOIR);
    }

    private ModItems() {
    }

    static void register(IEventBus modBus) {
        for (var tier : StorageTiers.CELLS) {
            ITEMS.registerSimpleItem("enchantment_storage_component_" + tier.capacityKiB() + "k");
        }
        for (var tier : StorageTiers.CELLS) {
            ITEMS.registerItem("enchantment_storage_cell_" + tier.capacityKiB() + "k",
                    properties -> new EnchantmentStorageCell(properties, tier));
        }
        ITEMS.registerSimpleItem("enchantment_storage_housing");

        if (hasWirelessTerminals()) {
            WirelessEnchantmentTerminal.register(modBus, ITEMS);
        }
        if (ModList.get().isLoaded("neoecoae")) {
            EcoItems.register(modBus, ITEMS);
        }

        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.aeenchantment"))
                .icon(() -> TERMINAL.toStack())
                .displayItems((parameters, output) -> {
                    boolean standaloneExperience = ModFluids.sharedExperience() == ModFluids.EXPERIENCE.get();
                    for (var item : ITEMS.getEntries()) {
                        if (item != EXPERIENCE_BUCKET || standaloneExperience) {
                            output.accept(item.get());
                        }
                    }
                })
                .build());

        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    static boolean hasWirelessTerminals() {
        var mods = ModList.get();
        return mods.isLoaded("ae2wtlib") && mods.isLoaded("ae2wtlib_api");
    }
}
