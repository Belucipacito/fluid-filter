package com.fluidfilter;

import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * How Create evaluates a selector. Fluid tests are inherited (they read the fluid through the item's
 * FluidHandler capability); item tests always fail because this is a fluid-only filter.
 */
public class FluidFilterStack extends FilterItemStack {
    public FluidFilterStack(ItemStack filter) {
        super(filter);
    }

    @Override
    public boolean test(Level world, ItemStack stack, boolean matchNBT) {
        return false;
    }
}
