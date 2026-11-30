package dev.aeenchantment;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.blockentity.misc.ChargerBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

final class EnchanterBlockEntity extends ChargerBlockEntity {
    static final int XP_PER_CRYSTAL = 9;
    private static final int EXPERIENCE_PER_CRYSTAL = XP_PER_CRYSTAL * ModFluids.MILLIBUCKETS_PER_XP;
    private static final int POWER_PER_CRYSTAL = POWER_MAXIMUM_AMOUNT;
    private static final int POWER_PER_GRID_TICK = POWER_PER_CRYSTAL / 2;
    private static final int TANK_CAPACITY = 20_000;

    private final ExperienceTank tank = new ExperienceTank(TANK_CAPACITY, ModFluids::enchanterExperience, () -> {
        setChanged();
        getMainNode().ifPresent((grid, node) -> grid.getTickManager().alertDevice(node));
    });

    EnchanterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.ENCHANTER_ENTITY.get(), pos, state);
        ((AppEngInternalInventory) getInternalInventory()).setFilter(new IAEItemFilter() {
            @Override
            public boolean allowInsert(InternalInventory inventory, int slot, ItemStack stack) {
                return isInput(stack);
            }

            @Override
            public boolean allowExtract(InternalInventory inventory, int slot, int amount) {
                return inventory.getStackInSlot(slot).is(ModItems.IMBUED_CRYSTAL.get());
            }
        });
    }

    static boolean isInput(ItemStack stack) {
        return stack.is(AEItems.CERTUS_QUARTZ_CRYSTAL.asItem());
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        var inventory = getInternalInventory();
        if (!isInput(inventory.getStackInSlot(0)) || !hasExperienceForCrystal()) {
            return TickRateModulation.SLOWER;
        }

        double neededPower = POWER_PER_CRYSTAL - getInternalCurrentPower();
        if (neededPower > 0) {
            var energy = node.getGrid().getEnergyService();
            double received = energy.extractAEPower(Math.min(neededPower, POWER_PER_GRID_TICK),
                    Actionable.MODULATE, PowerMultiplier.ONE);
            funnelPowerIntoStorage(received, Actionable.MODULATE);
        }
        if (getInternalCurrentPower() >= POWER_PER_CRYSTAL) {
            extractAEPower(POWER_PER_CRYSTAL, Actionable.MODULATE, PowerMultiplier.ONE);
            addExperience(-EXPERIENCE_PER_CRYSTAL);
            inventory.setItemDirect(0, ModItems.IMBUED_CRYSTAL.toStack());
        }
        return TickRateModulation.FASTER;
    }

    @Override
    protected double funnelPowerIntoStorage(double amount, Actionable mode) {
        double excess = super.funnelPowerIntoStorage(amount, mode);
        if (mode == Actionable.MODULATE && excess < amount) {
            setChanged();
        }
        return excess;
    }

    IFluidHandler tank() {
        return tank;
    }

    int experienceAmount() {
        return tank.amount();
    }

    boolean hasExperienceForCrystal() {
        return experienceAmount() >= EXPERIENCE_PER_CRYSTAL;
    }

    int remainingCapacity() {
        return tank.remainingCapacity();
    }

    void addExperience(int amount) {
        tank.changeAmount(amount);
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("experience", tank.amount());
    }

    @Override
    public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadTag(tag, registries);
        int stored = tag.contains("experience", Tag.TAG_INT) ? tag.getInt("experience")
                : new FluidTank(TANK_CAPACITY).readFromNBT(registries, tag.getCompound("tank")).getFluidAmount();
        tank.load(stored);
    }
}
