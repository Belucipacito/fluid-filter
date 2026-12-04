package com.fluidfilter;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    private ModRegistry() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FluidFilterMod.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, FluidFilterMod.MOD_ID);

    /** The selected fluid, stored as its registry id (e.g. "minecraft:water"). Absent = nothing selected. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> FLUID =
            COMPONENTS.register("fluid", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());

    public static final DeferredItem<FluidFilterItem> FLUID_SELECTOR =
            ITEMS.registerItem("fluid_filter", FluidFilterItem::new, new Item.Properties());

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
    }
}
