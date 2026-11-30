package dev.aeenchantment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class ExperienceReservoirBlockEntity extends BlockEntity implements MenuProvider {
    static final int CAPACITY = 64_000;
    static final String EXPERIENCE_TAG = "experience";
    private final ExperienceTank tank = new ExperienceTank(CAPACITY, ModFluids::sharedExperience, this::setChanged);

    ExperienceReservoirBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.EXPERIENCE_RESERVOIR_ENTITY.get(), pos, state);
    }

    ExperienceTank tank() {
        return tank;
    }

    @Override
    public Component getDisplayName() {
        return ModBlocks.EXPERIENCE_RESERVOIR.get().getName();
    }

    @Override
    public ExperienceReservoirMenu createMenu(int id, Inventory inventory, Player player) {
        return new ExperienceReservoirMenu(id, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (tank.amount() > 0) {
            tag.putInt(EXPERIENCE_TAG, tank.amount());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.load(tag.getInt(EXPERIENCE_TAG));
    }
}
