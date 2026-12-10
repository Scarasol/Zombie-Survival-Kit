package com.scarasol.zombiekit.client.screen;

import com.scarasol.zombiekit.inventory.GeneratorMenu;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;

public class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("zombiekit:textures/screens/gui/gui_with_slots.png");
    private static final ResourceLocation SLOT = new ResourceLocation("zombiekit:textures/screens/gui/slot.png");
    private static final ResourceLocation FURNACE = new ResourceLocation("minecraft:textures/gui/container/furnace.png");
    private Button power;

    public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 180;
        this.imageHeight = 193;
        this.inventoryLabelY = 100;
    }

    @Override
    protected void init() {
        super.init();
        power = addRenderableWidget(Button.builder(getPowerLabel(), button -> {
            if (minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 9, topPos + 47, 56, 20).build());
        power.setTooltip(Tooltip.create(Component.translatable("gui.zombiekit.generator.power")));
    }

    private Component getPowerLabel() {
        return Component.translatable(menu.isEnabled() ? "gui.zombiekit.generator.turn_off" : "gui.zombiekit.generator.turn_on");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        power.setMessage(getPowerLabel());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Extend the plain machine panel while retaining the inventory frame at native resolution.
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, 180, 80, 180, 175);
        graphics.blit(TEXTURE, leftPos, topPos + 80, 0, 60, 180, 18, 180, 175);
        graphics.blit(TEXTURE, leftPos, topPos + 98, 0, 80, 180, 95, 180, 175);
        graphics.blit(SLOT, leftPos + 28, topPos + 25, 0, 0, 18, 18, 18, 18);
        if (!menu.getSlot(0).hasItem()) {
            RenderSystem.setShaderColor(0.55f, 0.55f, 0.55f, 0.65f);
            graphics.renderFakeItem(new ItemStack(ZombieKitItems.ALCOHOL.get()), leftPos + 29, topPos + 26);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
        graphics.blit(FURNACE, leftPos + 145, topPos + 71, 111, 30, 26, 26);
        int barLeft = leftPos + 70;
        int barTop = topPos + 42;
        int width = menu.getMaxEnergy() > 0 ? (int) (101L * Math.min(menu.getEnergy(), menu.getMaxEnergy()) / menu.getMaxEnergy()) : 0;
        graphics.fill(barLeft, barTop, barLeft + 101, barTop + 4, 0xFF555555);
        graphics.fill(barLeft, barTop, barLeft + width, barTop + 4, 0xFF257E5F);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = Component.translatable(switch (menu.getStatus()) {
            case GeneratorMenu.RUNNING -> "gui.zombiekit.generator.running";
            case GeneratorMenu.NO_FUEL -> "gui.zombiekit.generator.no_fuel";
            case GeneratorMenu.STANDBY -> "gui.zombiekit.generator.standby";
            default -> "gui.zombiekit.generator.off";
        });
        drawReading(graphics, status, 70, 19, 101);
        drawReading(graphics, Component.literal(menu.getEnergy() + "/" + menu.getMaxEnergy() + " FE"), 70, 31, 101);
        drawReading(graphics, Component.translatable("gui.zombiekit.generator.rates", menu.getGeneration(), menu.getOutput()), 70, 51, 101);
        drawReading(graphics, Component.translatable("gui.zombiekit.generator.fuel", ((long) menu.getBurnTime() + 19) / 20), 10, 73, 128);
        drawReading(graphics, Component.translatable("gui.zombiekit.generator.wireless", menu.getWirelessTargets(), menu.getWirelessRange()), 10, 85, 128);
    }

    private void drawReading(GuiGraphics graphics, Component text, int x, int y, int maxWidth) {
        float scale = Math.min(1, (float) maxWidth / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, 0x404040, false);
        graphics.pose().popPose();
    }
}
