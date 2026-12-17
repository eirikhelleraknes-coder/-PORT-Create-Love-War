package net.pttheta.loveandwar.gun.workbench.client;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.pttheta.loveandwar.gun.workbench.WorkbenchMenu;

public class WorkbenchScreen extends AbstractContainerScreen<WorkbenchMenu> {
    private static final int PANEL_COLOR = -1071636448;
    private static final int BORDER_COLOR = -7631989;
    private static final int SLOT_COLOR = -13158601;
    private static final int SLOT_SUPPORTED_BORDER = 0xFF4A9E5C;
    private static final int SLOT_UNSUPPORTED_COLOR = 0xCC1B1B1B;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 210;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int craftButtonY = 18 + (this.menu.blockEntity().partsInv().getSlots() + 4) / 5 * 18 + 2;
        this.addRenderableWidget(
            Button.builder(
                    Component.translatable("gui.createloveandwar.workbench.craft"),
                    b -> Minecraft.getInstance().gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.CRAFT_BUTTON)
                )
                .bounds(this.leftPos + 116, this.topPos + craftButtonY, 52, 14)
                .build()
        );
        this.addRenderableWidget(
            Button.builder(
                    Component.translatable("gui.createloveandwar.workbench.paint"),
                    b -> Minecraft.getInstance().gameMode.handleInventoryButtonClick(this.menu.containerId, WorkbenchMenu.PAINT_BUTTON)
                )
                .bounds(this.leftPos + 136, this.topPos + 72, 34, 16)
                .build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        super.renderTooltip(graphics, x, y);
        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem()) {
            int partsCount = this.menu.blockEntity().partsInv().getSlots();
            int gunIdx = partsCount + 1;
            int idx = this.hoveredSlot.index;
            if (idx == gunIdx) {
                graphics.renderComponentTooltip(
                    this.font,
                    List.of(
                        Component.translatable("gui.createloveandwar.workbench.slot.gun").withStyle(ChatFormatting.YELLOW),
                        Component.translatable("gui.createloveandwar.workbench.slot.gun.hint").withStyle(ChatFormatting.GRAY)
                    ),
                    x,
                    y
                );
            } else if (idx > gunIdx && idx <= gunIdx + WorkbenchMenu.ATTACHMENT_CATEGORIES.length) {
                String cat = WorkbenchMenu.ATTACHMENT_CATEGORIES[idx - gunIdx - 1];
                Component status = !this.menu.hasGunInModifySlot()
                    ? Component.translatable("gui.createloveandwar.workbench.slot.no_gun").withStyle(ChatFormatting.DARK_GRAY)
                    : (this.menu.isAttachmentCategorySupported(cat)
                        ? Component.translatable("gui.createloveandwar.workbench.slot.supported").withStyle(ChatFormatting.GREEN)
                        : Component.translatable("gui.createloveandwar.workbench.slot.unsupported").withStyle(ChatFormatting.RED));
                graphics.renderComponentTooltip(
                    this.font,
                    List.of(
                        Component.translatable("gui.createloveandwar.workbench.slot." + cat).withStyle(ChatFormatting.WHITE),
                        status
                    ),
                    x,
                    y
                );
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, PANEL_COLOR);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + 1, BORDER_COLOR);
        graphics.fill(this.leftPos, this.topPos + this.imageHeight - 1, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, BORDER_COLOR);

        int partsCount = this.menu.blockEntity().partsInv().getSlots();
        int gunIdx = partsCount + 1;
        boolean hasGun = this.menu.hasGunInModifySlot();

        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            int sx = this.leftPos + slot.x - 1;
            int sy = this.topPos + slot.y - 1;
            if (i > gunIdx && i <= gunIdx + WorkbenchMenu.ATTACHMENT_CATEGORIES.length) {
                String cat = WorkbenchMenu.ATTACHMENT_CATEGORIES[i - gunIdx - 1];
                if (hasGun && this.menu.isAttachmentCategorySupported(cat)) {
                    graphics.fill(sx - 1, sy - 1, sx + 19, sy + 19, SLOT_SUPPORTED_BORDER);
                    graphics.fill(sx, sy, sx + 18, sy + 18, SLOT_COLOR);
                } else {
                    graphics.fill(sx, sy, sx + 18, sy + 18, hasGun ? SLOT_UNSUPPORTED_COLOR : SLOT_COLOR);
                }
            } else {
                graphics.fill(sx, sy, sx + 18, sy + 18, SLOT_COLOR);
            }
        }

        graphics.drawString(this.font, "→", this.leftPos + 103, this.topPos + 40, 0xAAAAAA, false);
        graphics.drawString(this.font, "→", this.leftPos + 30, this.topPos + 76, 0x888888, false);

        if (this.menu.blockEntity().isCrafting()) {
            int total = Math.max(1, this.menu.blockEntity().craftTicksTotal());
            int remaining = this.menu.blockEntity().craftTicksRemaining();
            int width = (int) (34.0 * (double) (total - remaining) / (double) total);
            graphics.fill(this.leftPos + 116, this.topPos + 30, this.leftPos + 150, this.topPos + 33, 0xFF333333);
            graphics.fill(this.leftPos + 116, this.topPos + 30, this.leftPos + 116 + Math.max(0, width), this.topPos + 33, -12603585);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFFFFF, false);
    }
}
