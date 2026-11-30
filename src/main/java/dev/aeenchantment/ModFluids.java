package dev.aeenchantment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegistryManager;

final class ModFluids {
    static final int MILLIBUCKETS_PER_XP = 20;
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, AEEnchantment.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, AEEnchantment.ID);
    private static final ResourceLocation INDUSTRY_EXPERIENCE_MAP =
            ResourceLocation.fromNamespaceAndPath("create_enchantment_industry", "unit/experience");
    private static final ResourceLocation SOPHISTICATED_EXPERIENCE =
            ResourceLocation.fromNamespaceAndPath("sophisticatedcore", "xp_still");
    private static final ResourceLocation INDUSTRY_EXPERIENCE =
            ResourceLocation.fromNamespaceAndPath("create_enchantment_industry", "experience");
    private static final ResourceLocation ENDER_IO_EXPERIENCE =
            ResourceLocation.fromNamespaceAndPath("enderio", "fluid_xp_juice_still");

    static final DeferredHolder<FluidType, FluidType> EXPERIENCE_TYPE = TYPES.register("experience",
            () -> new FluidType(FluidType.Properties.create().descriptionId("fluid.aeenchantment.experience")
                    .canConvertToSource(false)));
    static final DeferredHolder<Fluid, FlowingFluid> EXPERIENCE = FLUIDS.register("experience",
            () -> new BaseFlowingFluid.Source(experienceProperties()));
    static final DeferredHolder<Fluid, FlowingFluid> FLOWING_EXPERIENCE = FLUIDS.register("flowing_experience",
            () -> new BaseFlowingFluid.Flowing(experienceProperties()));

    private ModFluids() {
    }

    private static BaseFlowingFluid.Properties experienceProperties() {
        return new BaseFlowingFluid.Properties(EXPERIENCE_TYPE, EXPERIENCE, FLOWING_EXPERIENCE)
                .block(ModBlocks.EXPERIENCE).bucket(ModItems.EXPERIENCE_BUCKET);
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
        modBus.addListener(ModFluids::registerExperiencePack);
    }

    private static void registerExperiencePack(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA
                && RegistryManager.getDataMap(Registries.FLUID, INDUSTRY_EXPERIENCE_MAP) != null) {
            event.addPackFinders(AEEnchantment.id("compat/create_enchantment_industry"), PackType.SERVER_DATA,
                    Component.literal("AE Enchantment: Create Enchantment Industry"), PackSource.BUILT_IN, true,
                    Pack.Position.TOP);
        }
    }

    static Fluid sharedExperience() {
        return BuiltInRegistries.FLUID.getOptional(SOPHISTICATED_EXPERIENCE)
                .or(() -> BuiltInRegistries.FLUID.getOptional(ENDER_IO_EXPERIENCE)).orElseGet(EXPERIENCE::get);
    }

    static Fluid enchanterExperience() {
        var shared = sharedExperience();
        return shared == EXPERIENCE.get() ? BuiltInRegistries.FLUID.getOptional(INDUSTRY_EXPERIENCE).orElse(shared) : shared;
    }

    static int experienceVolumeMultiplier(Fluid fluid) {
        if (fluid.isSame(EXPERIENCE.get())) {
            return 1;
        }
        return switch (BuiltInRegistries.FLUID.getKey(fluid).toString()) {
            case "sophisticatedcore:xp_still", "sophisticatedcore:xp_flowing",
                    "enderio:fluid_xp_juice_still", "enderio:fluid_xp_juice_flowing" -> 1;
            case "create_enchantment_industry:experience", "create_enchantment_industry:flowing_experience" ->
                MILLIBUCKETS_PER_XP;
            default -> 0;
        };
    }
}
