package dev.aeenchantment;

import java.util.function.Supplier;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

final class ExperienceTank implements IFluidHandler {
    private final int capacity;
    private final Supplier<Fluid> outputFluid;
    private final Runnable onChange;
    // One player XP point always occupies twenty internal units.
    private int amount;

    ExperienceTank(int capacity, Supplier<Fluid> outputFluid, Runnable onChange) {
        this.capacity = capacity;
        this.outputFluid = outputFluid;
        this.onChange = onChange;
    }

    int amount() {
        return amount;
    }

    int remainingCapacity() {
        return capacity - amount;
    }

    void changeAmount(int difference) {
        int previous = amount;
        load(amount + difference);
        if (previous != amount) {
            onChange.run();
        }
    }

    void load(int stored) {
        amount = Math.clamp(stored, 0, capacity);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return tank == 0 ? drain(Integer.MAX_VALUE, FluidAction.SIMULATE) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return tank == 0 ? capacity / ModFluids.experienceVolumeMultiplier(outputFluid.get()) : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return tank == 0 && !stack.isEmpty() && ModFluids.experienceVolumeMultiplier(stack.getFluid()) > 0;
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        int multiplier = ModFluids.experienceVolumeMultiplier(stack.getFluid());
        if (stack.isEmpty() || multiplier == 0) {
            return 0;
        }
        int inserted = Math.min(stack.getAmount(), remainingCapacity() / multiplier);
        if (inserted > 0 && action.execute()) {
            changeAmount(inserted * multiplier);
        }
        return inserted;
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        return FluidStack.isSameFluidSameComponents(stack, getFluidInTank(0))
                ? drain(stack.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int limit, FluidAction action) {
        var fluid = outputFluid.get();
        int multiplier = ModFluids.experienceVolumeMultiplier(fluid);
        int extracted = Math.min(limit, amount / multiplier);
        if (extracted <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            changeAmount(-extracted * multiplier);
        }
        return new FluidStack(fluid, extracted);
    }
}
