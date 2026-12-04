package com.fluidfilter;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> server: "put this fluid into the selector in my hand". "minecraft:empty" clears it. */
public record SelectFluidPayload(ResourceLocation fluid, boolean offHand) implements CustomPacketPayload {
    public static final Type<SelectFluidPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FluidFilterMod.MOD_ID, "select_fluid"));

    public static final StreamCodec<ByteBuf, SelectFluidPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SelectFluidPayload::fluid,
            ByteBufCodecs.BOOL, SelectFluidPayload::offHand,
            SelectFluidPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectFluidPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            ItemStack stack = player.getItemInHand(payload.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (!(stack.getItem() instanceof FluidFilterItem)) return;

            // Never trust the client: only accept ids that really exist in the fluid registry.
            if (!BuiltInRegistries.FLUID.containsKey(payload.fluid())) return;
            Fluid fluid = BuiltInRegistries.FLUID.get(payload.fluid());
            if (fluid != Fluids.EMPTY && !fluid.isSource(fluid.defaultFluidState())) return;

            FluidFilterItem.setFluid(stack, fluid);
        });
    }
}
