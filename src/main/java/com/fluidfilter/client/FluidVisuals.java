package com.fluidfilter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class FluidVisuals {
    private static final int FALLBACK_GRAY = 0xFFB0B0B0;
    private static final Map<Fluid, Integer> AVERAGE_COLORS = new HashMap<>();

    private FluidVisuals() {}

    /**
     * Colour for the drop on the item icon. Fluids that have a real tint (water) use it. Fluids whose
     * colour is baked into the texture (lava, honey, most modded fluids) have a white tint, so for those
     * the average colour of the fluid's own texture is used instead.
     */
    public static int itemColor(Fluid fluid) {
        int tint = tint(fluid);
        if ((tint & 0xFFFFFF) != 0xFFFFFF) return tint;
        return AVERAGE_COLORS.computeIfAbsent(fluid, FluidVisuals::averageTextureColor);
    }

    private static int averageTextureColor(Fluid fluid) {
        ResourceLocation texture = IClientFluidTypeExtensions.of(fluid).getStillTexture();
        if (texture == null) return FALLBACK_GRAY;
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(),
                "textures/" + texture.getPath() + ".png");
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(file)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) return FALLBACK_GRAY;
            int size = Math.min(image.getWidth(), image.getHeight()); // first frame of an animated strip
            long r = 0, g = 0, b = 0, count = 0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) < 16) continue; // skip transparent pixels
                    r += (argb >> 16) & 0xFF;
                    g += (argb >> 8) & 0xFF;
                    b += argb & 0xFF;
                    count++;
                }
            }
            if (count == 0) return FALLBACK_GRAY;
            return 0xFF000000 | (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
        } catch (IOException | RuntimeException e) {
            return FALLBACK_GRAY;
        }
    }

    /** ARGB tint for a fluid. */
    public static int tint(Fluid fluid) {
        int color = IClientFluidTypeExtensions.of(fluid).getTintColor();
        if ((color & 0xFFFFFF) == 0xFFFFFF && fluid.isSame(Fluids.WATER)) {
            color = 0x3F76E4; // vanilla water is tinted per biome; use its default colour
        }
        return color | 0xFF000000;
    }

    public static void renderIcon(GuiGraphics graphics, Fluid fluid, int x, int y) {
        ResourceLocation texture = IClientFluidTypeExtensions.of(fluid).getStillTexture();
        if (texture == null) return;
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        int color = tint(fluid);
        graphics.blit(x, y, 0, 16, 16, sprite,
                ((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, 1f);
    }
}
