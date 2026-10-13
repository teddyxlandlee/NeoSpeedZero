/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.view;

import java.util.List;
import java.util.Objects;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import org.jspecify.annotations.Nullable;

import org.apache.commons.compress.utils.Lists;

@Environment(EnvType.CLIENT)
abstract class AbstractSlottedScreen extends Screen {
    protected int imageWidth = 176;
    protected int imageHeight = 166;
    protected int leftPos, topPos;

    protected final List<FakeSlot> slots = Lists.newArrayList();
    protected int hoveredSlotIndex = -1;

    private static final Identifier SLOT_HIGHLIGHT_BACK_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_back");
    private static final Identifier SLOT_HIGHLIGHT_FRONT_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_front");

    protected AbstractSlottedScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        final int leftPos = this.leftPos;
        final int topPos = this.topPos;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(leftPos, topPos);
        guiGraphics.text(this.font, this.title, 8, 6, 0xff404040, false);
        this.findHoveredSlot(mouseX, mouseY);
        renderSlotHighlightBack(guiGraphics);
        this.renderSlots(guiGraphics);
        renderSlotHighlightFront(guiGraphics);
        guiGraphics.pose().popMatrix();

        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
        this.renderExtraBackground(guiGraphics, mouseX, mouseY, partialTick);
    }

    protected abstract void renderExtraBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick);

    protected void renderSlots(GuiGraphicsExtractor guiGraphics) {
        for (FakeSlot slot : this.slots) {
            slot.render(guiGraphics, getFont());
        }
    }

    private void findHoveredSlot(double mouseX, double mouseY) {
        for (int i = 0; i < slots.size(); i++) {
            if (isHovering(slots.get(i), mouseX, mouseY)) {
                hoveredSlotIndex = i;
                return;
            }
        }
        // found nothing
        hoveredSlotIndex = -1;
    }

    protected boolean isHovering(int x, int y, double mouseX, double mouseY) {
        int i = this.leftPos;
        int j = this.topPos;
        mouseX -= i;
        mouseY -= j;
        return mouseX >= x - 1 && mouseX < x + 16 + 1 && mouseY >= y - 1 && mouseY < y + 16 + 1;
    }

    protected boolean isHovering(FakeSlot fakeSlot, double mouseX, double mouseY) {
        return isHovering(fakeSlot.x(), fakeSlot.y(), mouseX, mouseY);
    }

    private @Nullable FakeSlot getCachedHoveredSlot() {
        final int index = hoveredSlotIndex;
        if (index < 0 || index >= slots.size()) return null;
        return slots.get(index);
    }

    private void renderSlotHighlightBack(GuiGraphicsExtractor guiGraphics) {
        FakeSlot cachedHoveredSlot = this.getCachedHoveredSlot();
        if (cachedHoveredSlot != null) {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT_BACK_SPRITE, cachedHoveredSlot.x() - 4, cachedHoveredSlot.y() - 4, 24, 24);
        }
    }

    private void renderSlotHighlightFront(GuiGraphicsExtractor guiGraphics) {
        FakeSlot cachedHoveredSlot = this.getCachedHoveredSlot();
        if (cachedHoveredSlot != null) {
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT_FRONT_SPRITE, cachedHoveredSlot.x() - 4, cachedHoveredSlot.y() - 4, 24, 24);
        }
    }

    protected void renderTooltip(GuiGraphicsExtractor guiGraphics, int x, int y) {
        FakeSlot cachedHoveredSlot = this.getCachedHoveredSlot();
        if (cachedHoveredSlot != null) {
            ItemStack itemStack = cachedHoveredSlot.getItemStack();
            if (itemStack.isEmpty()) return;
            guiGraphics.setTooltipForNextFrame(
                    this.font, getTooltipFromItem(this.minecraft, itemStack), itemStack.getTooltipImage(), x, y, itemStack.get(DataComponents.TOOLTIP_STYLE)
            );
        }
    }

    protected static class FakeSlot {
        private final int x, y;
        private ItemStack itemStack;

        public FakeSlot(int x, int y, @Nullable ItemStack itemStack) {
            this.x = x;
            this.y = y;
            this.itemStack = orEmpty(itemStack);
        }

        private static ItemStack orEmpty(@Nullable ItemStack stack) {
            return Objects.requireNonNullElse(stack, ItemStack.EMPTY);
        }

        public FakeSlot(int x, int y) {
            this(x, y, ItemStack.EMPTY);
        }

        public int x() { return x; }
        public int y() { return y; }

        public ItemStack getItemStack() {
            return itemStack;
        }

        public void setItemStack(@Nullable ItemStack itemStack) {
            this.itemStack = orEmpty(itemStack);
        }

        public void render(GuiGraphicsExtractor guiGraphics, Font font) {
            guiGraphics.item(getItemStack(), x(), y());
            guiGraphics.itemDecorations(font, getItemStack(), x(), y());
        }
    }
}
