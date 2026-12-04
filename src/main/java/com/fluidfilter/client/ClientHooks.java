package com.fluidfilter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Only ever called on the logical client; kept in its own class so servers never load client code. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openScreen(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new FluidFilterScreen(hand));
    }
}
