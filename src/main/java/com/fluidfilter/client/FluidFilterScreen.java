package com.fluidfilter.client;

import com.fluidfilter.FluidFilterItem;
import com.fluidfilter.SelectFluidPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.locale.Language;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Searchable list of every fluid in the game. Click one to put it into the selector in your hand. */
public class FluidFilterScreen extends Screen {
    private static final int ROW_H = 20;

    private record Entry(Fluid fluid, ResourceLocation id, Component name, String searchKey) {}

    private static List<Entry> allEntries;

    private final InteractionHand hand;
    private final ResourceLocation current;

    private List<Entry> shown = List.of();
    private EditBox search;
    private String query = "";
    private int scroll;
    private int left, top, listW, listH, rows;
    private boolean draggingScrollbar;

    public FluidFilterScreen(InteractionHand hand) {
        super(Component.translatable("gui.fluidfilter.title"));
        this.hand = hand;
        Fluid held = Fluids.EMPTY;
        if (Minecraft.getInstance().player != null) {
            held = FluidFilterItem.getFluidType(Minecraft.getInstance().player.getItemInHand(hand));
        }
        this.current = held == Fluids.EMPTY ? null : BuiltInRegistries.FLUID.getKey(held);
    }

    private static List<Entry> buildEntries() {
        List<Entry> list = new ArrayList<>();
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid == Fluids.EMPTY || !fluid.isSource(fluid.defaultFluidState())) continue; // skip flowing variants
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
            Component name = fluid.getFluidType().getDescription();
            list.add(new Entry(fluid, id, name, (name.getString() + " " + id).toLowerCase(Locale.ROOT)));
        }
        list.sort(Comparator.comparing(e -> e.name().getString().toLowerCase(Locale.ROOT)));
        return list;
    }

    @Override
    protected void init() {
        if (allEntries == null) allEntries = buildEntries();

        listW = Math.min(280, this.width - 20);
        left = (this.width - listW) / 2;
        top = 52;
        rows = Math.max(3, (this.height - top - 36) / ROW_H);
        listH = rows * ROW_H;

        search = new EditBox(this.font, left, 28, listW, 18, Component.translatable("gui.fluidfilter.search"));
        search.setHint(Component.translatable("gui.fluidfilter.search"));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            scroll = 0;
            refilter();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        addRenderableWidget(Button.builder(Component.translatable("gui.fluidfilter.clear"), b -> pick(null))
                .bounds(left, top + listH + 6, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(left + listW - 100, top + listH + 6, 100, 20).build());

        refilter();
    }

    private void refilter() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            shown = allEntries;
        } else {
            shown = allEntries.stream().filter(e -> e.searchKey().contains(q)).toList();
        }
        clampScroll();
    }

    private void clampScroll() {
        scroll = Mth.clamp(scroll, 0, Math.max(0, shown.size() - rows));
    }

    /** @param entry the fluid to select, or null to clear the selector */
    private void pick(Entry entry) {
        ResourceLocation id = entry == null ? BuiltInRegistries.FLUID.getKey(Fluids.EMPTY) : entry.id();
        PacketDistributor.sendToServer(new SelectFluidPayload(id, hand == InteractionHand.OFF_HAND));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);

        graphics.fill(left - 1, top - 1, left + listW + 1, top + listH + 1, 0xFF555555);
        graphics.fill(left, top, left + listW, top + listH, 0xC0101010);

        int rowW = listW - 6;
        Entry hovered = null;
        for (int i = 0; i < rows; i++) {
            int index = scroll + i;
            if (index >= shown.size()) break;
            Entry entry = shown.get(index);
            int y = top + i * ROW_H;

            boolean isHovered = mouseX >= left && mouseX < left + rowW && mouseY >= y && mouseY < y + ROW_H;
            if (isHovered) {
                hovered = entry;
                graphics.fill(left, y, left + rowW, y + ROW_H, 0x40FFFFFF);
            }
            if (entry.id().equals(current)) {
                graphics.renderOutline(left, y, rowW, ROW_H, 0xFF55FF55);
            }
            FluidVisuals.renderIcon(graphics, entry.fluid(), left + 2, y + 2);
            graphics.drawString(this.font,
                    Language.getInstance().getVisualOrder(this.font.substrByWidth(entry.name(), rowW - 26)),
                    left + 24, y + 6, 0xFFFFFFFF);
        }

        if (shown.size() > rows) {
            int barH = scrollbarHeight();
            int barY = top + (listH - barH) * scroll / (shown.size() - rows);
            graphics.fill(left + listW - 5, top, left + listW - 1, top + listH, 0xFF202020);
            graphics.fill(left + listW - 5, barY, left + listW - 1, barY + barH,
                    draggingScrollbar ? 0xFFFFFFFF : 0xFFAAAAAA);
        }

        if (shown.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("gui.fluidfilter.nothing_found"),
                    this.width / 2, top + listH / 2 - 4, 0xFFAAAAAA);
        }

        if (hovered != null) {
            graphics.renderTooltip(this.font, Component.literal(hovered.id().toString()), mouseX, mouseY);
        }
    }

    private int scrollbarHeight() {
        return Math.max(10, listH * rows / Math.max(1, shown.size()));
    }

    /** Moves the list so that the scrollbar handle is centred on mouseY. */
    private void scrollToMouse(double mouseY) {
        int max = shown.size() - rows;
        if (max <= 0) return;
        int barH = scrollbarHeight();
        double ratio = (mouseY - top - barH / 2.0) / (listH - barH);
        scroll = Mth.clamp((int) Math.round(ratio * max), 0, max);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && shown.size() > rows
                && mouseX >= left + listW - 6 && mouseX < left + listW + 1
                && mouseY >= top && mouseY < top + listH) {
            draggingScrollbar = true;
            scrollToMouse(mouseY);
            return true;
        }
        if (button == 0 && mouseX >= left && mouseX < left + listW - 6 && mouseY >= top && mouseY < top + listH) {
            int index = scroll + (int) ((mouseY - top) / ROW_H);
            if (index >= 0 && index < shown.size()) {
                pick(shown.get(index));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar && button == 0) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)
                && search.isFocused() && !shown.isEmpty()) {
            pick(shown.get(0));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
