package com.fluidfilter;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reads the fluid that currently flows through a Create pipe. Done with reflection so this mod
 * does not need Create on its compile classpath. Everything fails soft (returns EMPTY).
 */
public final class CreatePipeCompat {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean initialized;
    private static boolean available;
    private static Object transportType;
    private static Method getBehaviour;
    private static Method getFlow;
    private static Field flowFluid;

    private CreatePipeCompat() {}

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> transport = Class.forName("com.simibubi.create.content.fluids.FluidTransportBehaviour");
            Class<?> behaviourType = Class.forName("com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType");
            Class<?> behaviour = Class.forName("com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour");
            Class<?> flow = Class.forName("com.simibubi.create.content.fluids.PipeConnection$Flow");
            transportType = transport.getField("TYPE").get(null);
            getBehaviour = behaviour.getMethod("get", BlockEntity.class, behaviourType);
            getFlow = transport.getMethod("getFlow", Direction.class);
            flowFluid = flow.getField("fluid");
            available = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Could not hook into Create pipes, pipe fluid picking is disabled", e);
        }
    }

    public static FluidStack getPipeFluid(Level level, BlockPos pos) {
        init();
        if (!available) return FluidStack.EMPTY;
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return FluidStack.EMPTY;
        try {
            Object behaviour = getBehaviour.invoke(null, be, transportType);
            if (behaviour == null) return FluidStack.EMPTY;
            for (Direction dir : Direction.values()) {
                Object flow = getFlow.invoke(behaviour, dir);
                if (flow == null) continue;
                Object fluid = flowFluid.get(flow);
                if (fluid instanceof FluidStack stack && !stack.isEmpty()) return stack;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // ignore, treat as empty
        }
        return FluidStack.EMPTY;
    }
}
