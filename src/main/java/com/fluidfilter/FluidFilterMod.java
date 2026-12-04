package com.fluidfilter;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(FluidFilterMod.MOD_ID)
public class FluidFilterMod {
    public static final String MOD_ID = "fluidfilter";

    public FluidFilterMod(IEventBus modBus) {
        ModRegistry.register(modBus);
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::addToCreativeTab);

        // LOW priority + receiveCanceled=false: if Create already handled the click (e.g. putting the
        // selector into a filter slot) it cancels the event and we stay out of the way.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, this::onRightClickBlock);
    }

    /** Puts the selector into Create's main creative tab, right after Create's other filters. */
    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().equals(ResourceLocation.fromNamespaceAndPath("create", "base"))) return;

        ItemStack selector = new ItemStack(ModRegistry.FLUID_SELECTOR.get());
        for (String anchorId : new String[]{"package_filter", "attribute_filter", "filter"}) {
            Item anchor = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", anchorId));
            if (anchor == Items.AIR) continue;
            try {
                event.insertAfter(new ItemStack(anchor), selector, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                return;
            } catch (RuntimeException ignored) {
                // anchor not in this tab, try the next one
            }
        }
        event.accept(selector);
    }

    /**
     * Without this, Create's own block logic runs first: a Create tank would treat the selector as a
     * bucket holding 1000 mB and pour it in (endlessly, since the selector can't really be drained).
     */
    private void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        if (!(stack.getItem() instanceof FluidFilterItem)) return;

        InteractionResult result = FluidFilterItem.handleBlockClick(
                event.getLevel(), event.getEntity(), stack, event.getPos(), event.getHitVec().getDirection());
        if (result != InteractionResult.PASS) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    /**
     * This is the whole trick: Create asks every filter item for Capabilities.FluidHandler.ITEM
     * (see GenericItemEmptying.canItemBeEmptied / emptyItem) to find out which fluid a fluid filter means.
     */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, ctx) -> new FluidFilterHandler(stack),
                ModRegistry.FLUID_SELECTOR.get());
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                SelectFluidPayload.TYPE,
                SelectFluidPayload.STREAM_CODEC,
                SelectFluidPayload::handle);
    }
}
