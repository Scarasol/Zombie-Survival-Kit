package com.scarasol.zombiekit.client.screen;

import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.inventory.ElectrolyzerMenu;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class ElectrolyzerScreen extends AbstractContainerScreen<ElectrolyzerMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("zombiekit:textures/screens/gui/gui_with_slots.png");
    private static final ResourceLocation SLOT = new ResourceLocation("zombiekit:textures/screens/gui/slot.png");
    private static final ResourceLocation ARROW_EMPTY = new ResourceLocation("zombiekit:textures/screens/gui/arrow_empty.png");
    private static final ResourceLocation ARROW = new ResourceLocation("zombiekit:textures/screens/gui/arrow.png");
    private static final int BACKGROUND_HEIGHT = 175;
    private static final int BACKGROUND_SPLIT = 80;
    private static final int STATUS_Y = ElectrolyzerMenu.getLaneY(ElectrolyzerBlockEntity.LANE_COUNT - 1) + 20;
    public static final int ARROW_X = 60;
    public static final int ARROW_WIDTH = 24;
    public static final int ARROW_HEIGHT = 17;

    public ElectrolyzerScreen(ElectrolyzerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 180;
        imageHeight = BACKGROUND_HEIGHT + ElectrolyzerMenu.INVENTORY_SHIFT;
        inventoryLabelY = 82 + ElectrolyzerMenu.INVENTORY_SHIFT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, BACKGROUND_SPLIT, imageWidth, BACKGROUND_HEIGHT);
        // Stretch the blank panel without moving or scaling the inventory slot artwork.
        int extra = ElectrolyzerMenu.INVENTORY_SHIFT;
        graphics.blit(BACKGROUND, leftPos, topPos + BACKGROUND_SPLIT, imageWidth, extra,
                0, BACKGROUND_SPLIT - 1, imageWidth, 1, imageWidth, BACKGROUND_HEIGHT);
        graphics.blit(BACKGROUND, leftPos, topPos + BACKGROUND_SPLIT + extra, 0, BACKGROUND_SPLIT,
                imageWidth, BACKGROUND_HEIGHT - BACKGROUND_SPLIT, imageWidth, BACKGROUND_HEIGHT);
        for (int lane = 0; lane < ElectrolyzerBlockEntity.LANE_COUNT; lane++) {
            int y = topPos + ElectrolyzerMenu.getLaneY(lane);
            graphics.blit(SLOT, leftPos + ElectrolyzerMenu.INPUT_X - 1, y - 1, 0, 0, 18, 18, 18, 18);
            for (int column = 0; column < ElectrolysisRecipe.MAX_RESULTS; column++)
                graphics.blit(SLOT, leftPos + ElectrolyzerMenu.getOutputX(column) - 1, y - 1,
                        0, 0, 18, 18, 18, 18);
            int arrowX = leftPos + ARROW_X;
            graphics.blit(ARROW_EMPTY, arrowX, y, 0, 0, ARROW_WIDTH, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT);
            int progressWidth = filledWidth(ARROW_WIDTH, menu.getProgress(lane), menu.getDuration(lane));
            if (progressWidth > 0)
                graphics.blit(ARROW, arrowX, y, 0, 0, progressWidth, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT);
        }
        drawBar(graphics, 10, STATUS_Y + 22, 160, menu.getEnergy(), menu.getCapacity(), 0xFF257E5F);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = Component.translatable(menu.isRunning() ? "gui.zombiekit.electrolyzer.running"
                : "gui.zombiekit.electrolyzer.standby");
        String energy = menu.getEnergy() + "/" + menu.getCapacity() + " FE";
        String rate = menu.getPower() + " FE/t";
        graphics.drawString(font, status, 10, STATUS_Y, 0x404040, false);
        graphics.drawString(font, rate, 170 - font.width(rate), STATUS_Y, 0x404040, false);
        graphics.drawString(font, energy, 10, STATUS_Y + 11, 0x404040, false);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int value, int max, int color) {
        int filled = filledWidth(width, value, max);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + 5, 0xFF555555);
        graphics.fill(leftPos + x, topPos + y, leftPos + x + filled, topPos + y + 5, color);
    }

    private static int filledWidth(int width, int value, int max) {
        return max > 0 ? (int) (Math.min(value, max) * (long) width / max) : 0;
    }
}
