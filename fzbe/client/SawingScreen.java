package com.fzbe.client;

import com.fzbe.menu.SawingMenu;
import com.fzbe.network.PacketHandler;
import com.fzbe.network.PacketSawGun;
import com.fzbe.sawing.SawingRecipe;
import com.fzbe.sawing.SawingRecipeManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class SawingScreen extends AbstractContainerScreen<SawingMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("fzbe", "textures/gui/sawing_table.png");
    private static final int PREVIEW_WIDTH = 128;
    private static final int PREVIEW_HEIGHT = 64;

    private Button sawButton;

    public SawingScreen(SawingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 224;
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = 133;
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        this.sawButton = this.addRenderableWidget(Button.builder(
            Component.translatable("gui.fzbe.saw"),
            btn -> PacketHandler.INSTANCE.sendToServer(new PacketSawGun())
        ).bounds(x + 60, y + 110, 56, 20).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (sawButton != null) sawButton.active = menu.canSaw();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderPreview(guiGraphics);

        // Показываем сообщение, если рецепт заблокирован обвесами
        if (menu.isBlockedByAttachments()) {
            Component msg = Component.translatable("gui.fzbe.pouch_blocked");
            int msgWidth = this.font.width(msg);
            int x = (this.width - this.imageWidth) / 2;
            int y = (this.height - this.imageHeight) / 2;
            guiGraphics.drawString(this.font, msg, 
                x + (this.imageWidth - msgWidth) / 2, y + 74, 0xFF5555, false);
        }

        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void renderPreview(GuiGraphics guiGraphics) {
        ItemStack gun = menu.getGunStack();
        if (gun.isEmpty()) return;

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        int previewX = x + (this.imageWidth - PREVIEW_WIDTH) / 2;
        int previewY = y + 20;

        SawingRecipe recipe = menu.findRecipe(gun, menu.getLeftTool(), menu.getRightTool());

        if (recipe != null) {
            // Рецепт найден (есть инструмент) - рисуем выходную картинку и оверлей
            if (recipe.previewOutput != null) {
                GuiUtils.renderAdaptiveImage(guiGraphics, recipe.previewOutput, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT, 128, 64);
            }
            if (recipe.overlay != null) {
                GuiUtils.renderAdaptiveImage(guiGraphics, recipe.overlay, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT, 128, 64);
            }
        } else {
            // Рецепт НЕ найден (нет инструмента) - рисуем входную картинку
            String itemId = SawingMenu.getUniversalId(gun);
            if (itemId != null) {
                for (SawingRecipe r : SawingRecipeManager.RECIPES) {
                    if (r.inputGunId.equals(itemId)) {
                        if (r.previewInput != null) {
                            GuiUtils.renderAdaptiveImage(guiGraphics, r.previewInput, previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT, 128, 64);
                        }
                        break;
                    }
                }
            }
        }
    }
}