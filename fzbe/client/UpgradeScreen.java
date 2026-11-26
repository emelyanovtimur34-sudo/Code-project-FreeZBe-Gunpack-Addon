package com.fzbe.client;

import com.fzbe.menu.UpgradeMenu;
import com.fzbe.network.PacketApplyUpgrade;
import com.fzbe.network.PacketHandler;
import com.fzbe.network.PacketSyncUpgrades;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public class UpgradeScreen extends AbstractContainerScreen<UpgradeMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("fzbe", "textures/gui/upgrade_table.png");
    private static final ResourceLocation MODULE_TEXTURE = new ResourceLocation("fzbe", "textures/gui/upgrade_module.png");

    private static final int MODULE_WIDTH = 73;
    private static final int MODULE_HEIGHT = 18;
    private static final int MAX_MODULES = 3;

    private String lastSignature = null;
    private PacketSyncUpgrades.UpgradeInfo hoveredUpgrade = null;

    public UpgradeScreen(UpgradeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 256;
        this.imageHeight = 188;
        this.titleLabelX = 7;
        this.titleLabelY = 7; 
    }

    @Override
    protected void init() {
        super.init();
        this.lastSignature = computeSignature(menu.getClientUpgrades());
        buildModuleWidgets();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        String current = computeSignature(menu.getClientUpgrades());
        if (!current.equals(lastSignature)) {
            lastSignature = current;
            rebuildWidgets();
        }
        // ВАЖНО: сбрасываем наведение каждый тик, если мышка не над виджетом
        hoveredUpgrade = null;
    }

    private void buildModuleWidgets() {
        List<PacketSyncUpgrades.UpgradeInfo> upgrades = menu.getClientUpgrades();
        int count = Math.min(upgrades.size(), MAX_MODULES);
        if (count == 0) return;

        int startX = this.leftPos + 19; 
        int startY = this.topPos + 83; 

        for (int i = 0; i < count; i++) {
            PacketSyncUpgrades.UpgradeInfo info = upgrades.get(i);
            int x = startX + i * MODULE_WIDTH; 
            int y = startY;
            int state = computeState(info);
            this.addRenderableWidget(new ModuleWidget(x, y, info, state));
        }
    }

    private int computeState(PacketSyncUpgrades.UpgradeInfo info) {
        // 1. Если в JSON указано, что уже применен (зеленый)
        if (info.alreadyApplied) return 2; 

        // 2. Проверяем NBT на актуальном оружии (если только что установили)
        ItemStack gun = menu.getInputSlots().getItem(0);
        List<String> applied = UpgradeMenu.getAppliedUpgrades(gun);
        if (applied.contains(info.id)) return 2; 

        // 3. Блокировки
        for (String block : info.blockedBy) if (applied.contains(block)) return 3; 
        for (String req : info.requiredPrevious) if (!applied.contains(req)) return 3; 
        
        // 4. Не хватает ресурсов/опыта
        if (!computeCanApply(info)) return 0; 

        return 1; 
    }

    private String computeSignature(List<PacketSyncUpgrades.UpgradeInfo> upgrades) {
        StringBuilder sb = new StringBuilder();
        for (PacketSyncUpgrades.UpgradeInfo u : upgrades) {
            sb.append(u.id).append(':').append(computeState(u)).append(';');
        }
        return sb.toString();
    }

    private boolean computeCanApply(PacketSyncUpgrades.UpgradeInfo info) {
        if (UpgradeMenu.getToolLevel(menu.getInputSlots().getItem(1)) < info.toolLevel) return false;
        if (this.minecraft.player == null || this.minecraft.player.experienceLevel < info.xpCost) return false;
        for (PacketSyncUpgrades.ResourceRequirement req : info.resources) {
            var key = ForgeRegistries.ITEMS.getKey(req.icon.getItem());
            if (key == null || countItem(key.toString()) < req.count) return false;
        }
        return true;
    }

    private int countItem(String itemId) {
        if (this.minecraft.player == null) return 0;
        int count = 0;
        for (int i = 0; i < this.minecraft.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = this.minecraft.player.getInventory().getItem(i);
            var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null && key.toString().equals(itemId)) count += stack.getCount();
        }
        return count;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        
        // Ищем наведенный виджет
        hoveredUpgrade = null;
        for (var widget : this.renderables) {
            if (widget instanceof ModuleWidget btn && btn.isHovered()) {
                hoveredUpgrade = btn.info;
                break;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
        
        ItemStack gun = menu.getInputSlots().getItem(0);
        if (!gun.isEmpty()) {
            // Превью "До"
            if (!menu.getClientUpgrades().isEmpty()) {
                ResourceLocation beforeTex = menu.getClientUpgrades().get(0).previewBefore;
                if (beforeTex != null) {
                    GuiUtils.renderAdaptiveImage(g, beforeTex, this.leftPos + 10, this.topPos + 25, 100, 50, 200, 100);
                }
            }

            // Превью "После"
            if (hoveredUpgrade != null && hoveredUpgrade.previewAfter != null) {
                GuiUtils.renderAdaptiveImage(g, hoveredUpgrade.previewAfter, this.leftPos + 146, this.topPos + 25, 100, 50, 200, 100);
            }
        }

        // Кастомный тултип
        if (hoveredUpgrade != null) {
            renderCustomTooltip(g, hoveredUpgrade, computeState(hoveredUpgrade), mouseX, mouseY);
        } else {
            this.renderTooltip(g, mouseX, mouseY);
        }
    }

    private void renderCustomTooltip(GuiGraphics g, PacketSyncUpgrades.UpgradeInfo info, int state, int mouseX, int mouseY) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        
        lines.add(Component.translatable(info.name).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.fzbe.upgrade.xp", info.xpCost).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.fzbe.upgrade.tool", info.toolLevel).withStyle(ChatFormatting.GRAY));
        
        if (!info.resources.isEmpty()) {
            lines.add(Component.translatable("gui.fzbe.upgrade.resources_header").withStyle(ChatFormatting.GRAY));
            for (PacketSyncUpgrades.ResourceRequirement req : info.resources) {
                var key = ForgeRegistries.ITEMS.getKey(req.icon.getItem());
                String itemId = key != null ? key.toString() : "";
                int have = countItemClient(itemId);
                boolean ok = have >= req.count;
                
                Component name = req.icon.isEmpty() ? Component.literal("Unknown") : req.icon.getHoverName();
                
                // Используем ключ локализации для строки ресурсов
                lines.add(Component.translatable("gui.fzbe.upgrade.resource_line", name, req.count, have)
                        .withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.RED));
            }
        }

        if (state == 2) lines.add(Component.translatable("gui.fzbe.upgrade.already_applied").withStyle(ChatFormatting.GREEN));
        else if (state == 3) lines.add(Component.translatable("gui.fzbe.upgrade.no_previous").withStyle(ChatFormatting.RED));
        else if (state == 0) lines.add(Component.translatable("gui.fzbe.upgrade.unavailable").withStyle(ChatFormatting.RED));

        g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    @Override
    public void rebuildWidgets() {
        this.clearWidgets();
        this.hoveredUpgrade = null; // Сбрасываем наведение при пересоздании
        this.init();
    }

    class ModuleWidget extends AbstractWidget {
        public final PacketSyncUpgrades.UpgradeInfo info;
        private final int state;

        public ModuleWidget(int x, int y, PacketSyncUpgrades.UpgradeInfo info, int state) {
            super(x, y, MODULE_WIDTH, MODULE_HEIGHT, Component.empty());
            this.info = info;
            this.state = state;
            this.setTooltip(Tooltip.create(Component.empty())); 
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            int color = 0xFFFFFFFF;
            if (state == 0) color = 0xFF888888; 
            else if (state == 2) color = 0xFF88FF88; 
            else if (state == 3) color = 0xFFFF8888; 
            
            RenderSystem.setShaderColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1.0f);
            g.blit(MODULE_TEXTURE, getX(), getY(), 0, 0, MODULE_WIDTH, MODULE_HEIGHT, MODULE_WIDTH, MODULE_HEIGHT);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            if (info.iconTexture != null) {
                GuiUtils.renderAdaptiveImage(g, info.iconTexture, getX() + 1, getY() + 1, 16, 16, 48, 48);
            }

            int textAreaX = getX() + 1 + 16 + 4; 
            int textAreaWidth = 50;
            String text = Component.translatable(info.shortName).getString();
            int textWidth = Minecraft.getInstance().font.width(text);
            if (textWidth > textAreaWidth) {
                text = Minecraft.getInstance().font.plainSubstrByWidth(text, textAreaWidth) + "...";
                textWidth = Minecraft.getInstance().font.width(text);
            }
            int textX = textAreaX + (textAreaWidth - textWidth) / 2;
            int textY = getY() + (MODULE_HEIGHT - Minecraft.getInstance().font.lineHeight) / 2;
            g.drawString(Minecraft.getInstance().font, text, textX, textY, 0xFFFFFF, true);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            // Клик работает ТОЛЬКО если состояние 1 (доступно)
            if (state == 1) {
                PacketHandler.INSTANCE.sendToServer(new PacketApplyUpgrade(menu.getPos(), info.id));
                // После клика сбрасываем наведение, чтобы тултип не залипал
                hoveredUpgrade = null; 
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {}
    }

    private static int countItemClient(String itemId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key != null && key.toString().equals(itemId)) count += stack.getCount();
        }
        return count;
    }
}