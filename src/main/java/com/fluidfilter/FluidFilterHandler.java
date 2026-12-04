package com.fluidfilter;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Makes the selector look like a "container holding 1000 mB of the selected fluid" to Create.
 * It is read-only: nothing can be filled into it or really drained out of it, so the selection can
 * never be consumed by pumps, spouts, item drains etc.
 */
public class FluidFilterHandler implements IFluidHandlerItem {
    public static final int AMOUNT = 1000;

    private final ItemStack container;

    public FluidFilterHandler(ItemStack container) {
        this.container = container;
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return FluidFilterItem.getFluid(container);
    }

    @Override
    public int getTankCapacity(int tank) {
        return AMOUNT;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        FluidStack inside = getFluidInTank(0);
        if (inside.isEmpty() || resource.isEmpty() || !FluidStack.isSameFluidSameComponents(inside, resource)) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack inside = getFluidInTank(0);
        if (inside.isEmpty() || maxDrain <= 0 || action.execute()) {
            // Create only ever simulates this call to learn which fluid the filter means.
            return FluidStack.EMPTY;
        }
        return inside.copyWithAmount(Math.min(maxDrain, inside.getAmount()));
    }
}
