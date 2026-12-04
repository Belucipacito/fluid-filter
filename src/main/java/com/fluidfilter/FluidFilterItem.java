package com.fluidfilter;

import com.fluidfilter.client.ClientHooks;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * Extends Create's FilterItem on purpose: Create's filter slots only consume the item in survival,
 * give the old filter back on replacement and drop it when the block is broken for real FilterItems.
 */
public class FluidFilterItem extends FilterItem {
    public FluidFilterItem(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- Create FilterItem contract

    @Override
    public FilterItemStack makeStackWrapper(ItemStack filter) {
        return new FluidFilterStack(filter);
    }

    @Override
    public DataComponentType<?> getComponentType() {
        return ModRegistry.FLUID.get();
    }

    @Override
    public ItemStack[] getFilterItems(ItemStack stack) {
        return new ItemStack[0]; // a fluid filter does not filter items
    }

    @Override
    public List<Component> makeSummary(ItemStack stack) {
        Fluid fluid = getFluidType(stack);
        if (fluid == Fluids.EMPTY) return List.of();
        return List.of(Component.translatable("tooltip.fluidfilter.fluid",
                getFluidName(fluid).copy().withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY));
    }

    /** We never open a menu: the selector has its own screen, opened from use(). */
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    // ---------------------------------------------------------------- stored fluid

    public static Fluid getFluidType(ItemStack stack) {
        ResourceLocation id = stack.get(ModRegistry.FLUID.get());
        if (id == null) return Fluids.EMPTY;
        return BuiltInRegistries.FLUID.get(id); // unknown id -> Fluids.EMPTY (registry default)
    }

    public static FluidStack getFluid(ItemStack stack) {
        Fluid fluid = getFluidType(stack);
        return fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, FluidFilterHandler.AMOUNT);
    }

    public static void setFluid(ItemStack stack, Fluid fluid) {
        fluid = toSource(fluid);
        if (fluid == Fluids.EMPTY) {
            stack.remove(ModRegistry.FLUID.get());
        } else {
            stack.set(ModRegistry.FLUID.get(), BuiltInRegistries.FLUID.getKey(fluid));
        }
    }

    public static Fluid toSource(Fluid fluid) {
        return fluid instanceof FlowingFluid flowing ? flowing.getSource() : fluid;
    }

    // ---------------------------------------------------------------- interaction

    /**
     * Right-click on a block (fallback, normally the RightClickBlock event handler gets there first).
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        return handleBlockClick(context.getLevel(), player, context.getItemInHand(),
                context.getClickedPos(), context.getClickedFace());
    }

    /**
     * Right-click on a block: copy the fluid from a tank / any fluid-handler block / Create pipe.
     * Sneak + right-click: clear.
     * Called from the RightClickBlock event (see {@link FluidFilterMod}) BEFORE the block itself reacts,
     * so that Create tanks, basins etc. never get the chance to "pour" the selector into themselves.
     *
     * @return PASS if the click has nothing to do with fluids and should behave as usual
     */
    public static InteractionResult handleBlockClick(Level level, Player player, ItemStack stack,
                                                     BlockPos pos, Direction face) {
        if (player.isShiftKeyDown()) {
            clear(level, player, stack);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        Fluid found = findFluidInBlock(level, pos, face);
        if (found == null) return InteractionResult.PASS; // not a container -> let use() handle it

        if (!level.isClientSide) {
            if (found == Fluids.EMPTY) {
                player.displayClientMessage(Component.translatable("message.fluidfilter.empty_container")
                        .withStyle(ChatFormatting.RED), true);
            } else {
                select(level, player, stack, found);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Right-click in the air (or at a block that is no fluid container):
     *  - looking at a fluid source block -> copy it,
     *  - otherwise open the searchable fluid list.
     * Sneak + right-click: clear.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            clear(level, player, stack);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() == HitResult.Type.BLOCK) {
            FluidState state = level.getFluidState(hit.getBlockPos());
            if (state.isSource()) {
                if (!level.isClientSide) select(level, player, stack, state.getType());
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }

        if (level.isClientSide) ClientHooks.openScreen(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void select(Level level, Player player, ItemStack stack, Fluid fluid) {
        setFluid(stack, fluid);
        player.displayClientMessage(Component.translatable("message.fluidfilter.selected",
                getFluidName(fluid).copy().withStyle(ChatFormatting.AQUA)), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.5f, 1.2f);
    }

    private static void clear(Level level, Player player, ItemStack stack) {
        if (level.isClientSide) return;
        if (getFluidType(stack) == Fluids.EMPTY) return;
        setFluid(stack, Fluids.EMPTY);
        player.displayClientMessage(Component.translatable("message.fluidfilter.cleared"), true);
        level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.5f, 1.2f);
    }

    /**
     * @return the fluid in the block, {@link Fluids#EMPTY} if the block is a fluid container that is
     *         currently empty, or {@code null} if the block has nothing to do with fluids.
     */
    private static Fluid findFluidInBlock(Level level, BlockPos pos, Direction face) {
        boolean isContainer = false;
        for (Direction side : new Direction[]{face, null}) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) continue;
            isContainer = true;
            for (int i = 0; i < handler.getTanks(); i++) {
                FluidStack inTank = handler.getFluidInTank(i);
                if (!inTank.isEmpty()) return toSource(inTank.getFluid());
            }
        }

        FluidStack pipeFluid = CreatePipeCompat.getPipeFluid(level, pos);
        if (!pipeFluid.isEmpty()) return toSource(pipeFluid.getFluid());

        return isContainer ? Fluids.EMPTY : null;
    }

    // ---------------------------------------------------------------- name / tooltip

    public static Component getFluidName(Fluid fluid) {
        return fluid.getFluidType().getDescription();
    }

    @Override
    public Component getName(ItemStack stack) {
        Fluid fluid = getFluidType(stack);
        if (fluid == Fluids.EMPTY) return super.getName(stack);
        return Component.translatable("item.fluidfilter.fluid_filter.filled", getFluidName(fluid));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Fluid fluid = getFluidType(stack);
        if (fluid == Fluids.EMPTY) {
            tooltip.add(Component.translatable("tooltip.fluidfilter.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.fluidfilter.fluid",
                    getFluidName(fluid).copy().withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.fluidfilter.usage_block").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.fluidfilter.usage_air").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.fluidfilter.usage_sneak").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.fluidfilter.usage_filter").withStyle(ChatFormatting.DARK_GRAY));
    }
}
