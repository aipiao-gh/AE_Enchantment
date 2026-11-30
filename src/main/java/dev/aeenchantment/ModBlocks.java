package dev.aeenchantment;

import appeng.api.AECapabilities;
import appeng.blockentity.AEBaseBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AEEnchantment.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AEEnchantment.ID);

    static final DeferredBlock<EnchanterBlock> ENCHANTER = BLOCKS.register("enchanter",
            () -> new EnchanterBlock(BlockBehaviour.Properties.of().strength(3).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    static final DeferredBlock<ExperienceReservoirBlock> EXPERIENCE_RESERVOIR = BLOCKS.register("experience_reservoir",
            () -> new ExperienceReservoirBlock(BlockBehaviour.Properties.of().strength(3).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));
    static final DeferredBlock<LiquidBlock> EXPERIENCE = BLOCKS.register("experience",
            () -> new LiquidBlock(ModFluids.EXPERIENCE.get(), BlockBehaviour.Properties.of().noCollission()
                    .replaceable().liquid().strength(100).noLootTable().pushReaction(PushReaction.DESTROY)));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnchanterBlockEntity>> ENCHANTER_ENTITY =
            BLOCK_ENTITIES.register("enchanter",
                    () -> BlockEntityType.Builder.of(EnchanterBlockEntity::new, ENCHANTER.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExperienceReservoirBlockEntity>> EXPERIENCE_RESERVOIR_ENTITY =
            BLOCK_ENTITIES.register("experience_reservoir",
                    () -> BlockEntityType.Builder.of(ExperienceReservoirBlockEntity::new, EXPERIENCE_RESERVOIR.get()).build(null));

    private ModBlocks() {
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(ModBlocks::setupEnchanter);
        modBus.addListener(ModBlocks::registerCapabilities);
    }

    private static void setupEnchanter(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ENCHANTER.get().setBlockEntity(EnchanterBlockEntity.class, ENCHANTER_ENTITY.get(), null, null);
            AEBaseBlockEntity.registerBlockEntityItem(ENCHANTER_ENTITY.get(), ENCHANTER.get().asItem());
        });
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENCHANTER_ENTITY.get(),
                (enchanter, context) -> enchanter);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENCHANTER_ENTITY.get(),
                EnchanterBlockEntity::getEnergyStorage);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENCHANTER_ENTITY.get(),
                EnchanterBlockEntity::getExposedItemHandler);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ENCHANTER_ENTITY.get(),
                (enchanter, side) -> enchanter.tank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, EXPERIENCE_RESERVOIR_ENTITY.get(),
                (reservoir, side) -> reservoir.tank());
    }
}
