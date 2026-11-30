package dev.aeenchantment;

import appeng.api.stacks.AEKeyType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AEEnchantment.ID)
public final class AEEnchantment {
    public static final String ID = "aeenchantment";

    public AEEnchantment(IEventBus modBus) {
        var keyTypes = DeferredRegister.create(AEKeyType.REGISTRY_KEY, ID);
        keyTypes.register("enchantment", () -> EnchantmentKey.TYPE);
        keyTypes.register(modBus);
        EnchantmentTerminalPart.registerModels();
        EnchantmentTerminalMenu.register(modBus);
        ExperienceReservoirMenu.register(modBus);
        ModFluids.register(modBus);
        ModBlocks.register(modBus);
        ModItems.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
