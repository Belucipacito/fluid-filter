package com.fluidfilter.client;

import com.fluidfilter.FluidFilterItem;
import com.fluidfilter.FluidFilterMod;
import com.fluidfilter.ModRegistry;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = FluidFilterMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    /** Layer 1 of the item model (the drop) is coloured like the selected fluid. */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 1) return 0xFFFFFFFF;
            Fluid fluid = FluidFilterItem.getFluidType(stack);
            if (fluid == Fluids.EMPTY) return 0xFF7A7A7A;
            return FluidVisuals.itemColor(fluid);
        }, ModRegistry.FLUID_SELECTOR.get());
    }
}
