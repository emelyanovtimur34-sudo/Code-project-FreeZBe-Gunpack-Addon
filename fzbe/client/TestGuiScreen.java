package com.fzbe.client;

import com.fzbe.network.PacketFzbeStat;
import com.fzbe.network.PacketHandler;
import com.fzbe.util.GunStatHelper;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TestGuiScreen extends Screen {

    private static final int PANEL_WIDTH = 220;
    private static final int ROW_HEIGHT = 20;
    private static final int HEADER_HEIGHT = 26;
    private static final int FOOTER_HEIGHT = 62;
    private static final int SCROLLBAR_WIDTH = 4;

    /** Несохранённый выбор — живёт вне init(), переживает resize */
    private final Map<String, Integer> pending = new HashMap<>();
    private final List<String> statKeys = new ArrayList<>(GunStatHelper.STATS.keySet());

    private int inventorySlot = -1;
    private ResourceLocation gunId = null;

    private int panelX, panelY, panelHeight;
    private int listTop, listBottom, visibleRows, scrollOffset, maxScroll;
    private int contentRight;

    private Button applyButton, resetButton, upButton, downButton;
    private boolean awaitingServer = false;
    private int awaitTicks = 0;

    public TestGuiScreen() {
        super(Component.translatable("gui.fzbe.mod_menu.title"));
    }

    // ВАЖНО: отключаем ванильный фон — иначе он рисуется ПОВЕРХ наших строк
    @Override
    public void renderBackground(GuiGraphics g) {
        // ничего не рисуем
    }

    private ItemStack getGun() {
        if (minecraft == null || minecraft.player == null) return ItemStack.EMPTY;
        if (inventorySlot < 0 || inventorySlot >= minecraft.player.getInventory().items.size()) return ItemStack.EMPTY;
        ItemStack stack = minecraft.player.getInventory().items.get(inventorySlot);
        if (stack.getItem() instanceof IGun iGun && gunId != null && iGun.getGunId(stack).equals(gunId)) {
            return stack;
        }
        return ItemStack.EMPTY;
    }

    private int active(String key) {
        return GunStatHelper.getStatUpgrade(getGun(), key);
    }

    private int selected(String key) {
        Integer p = pending.get(key);
        return p != null ? p : active(key);
    }

    @Override
    protected void init() {
        super.init();

        if (minecraft == null || minecraft.player == null) {
            onClose();
            return;
        }

        if (gunId == null) {
            ItemStack main = minecraft.player.getMainHandItem();
            if (!(main.getItem() instanceof IGun iGun)) {
                onClose();
                return;
            }
            inventorySlot = minecraft.player.getInventory().selected;
            gunId = iGun.getGunId(main);
        }

        if (getGun().isEmpty()) {
            onClose();
            return;
        }

        // Панель слева, всегда полностью внутри экрана
        panelX = 10;
        panelHeight = Mth.clamp(this.height - 20, 120, 360);
        panelY = Math.max(10, (this.height - panelHeight) / 2);

        listTop = panelY + HEADER_HEIGHT;
        listBottom = panelY + panelHeight - FOOTER_HEIGHT;
        if (listBottom < listTop + ROW_HEIGHT) {
            listBottom = listTop + ROW_HEIGHT;
        }
        visibleRows = Math.max(1, (listBottom - listTop) / ROW_HEIGHT);
        maxScroll = Math.max(0, statKeys.size() - visibleRows);
        scrollOffset = Mth.clamp(scrollOffset, 0, maxScroll);

        // Правая граница контента — ЕДИНАЯ для рендера и хит-теста
        contentRight = panelX + PANEL_WIDTH - 12 - (maxScroll > 0 ? SCROLLBAR_WIDTH + 6 : 0);

        upButton = downButton = null;
        if (maxScroll > 0) {
            upButton = Button.builder(Component.literal("▲"), b -> scroll(-1))
                    .bounds(panelX + PANEL_WIDTH - 18, listTop, 14, 14).build();
            downButton = Button.builder(Component.literal("▼"), b -> scroll(1))
                    .bounds(panelX + PANEL_WIDTH - 18, listBottom - 14, 14, 14).build();
            addRenderableWidget(upButton);
            addRenderableWidget(downButton);
        }

        int buttonY = panelY + panelHeight - 30;
        int halfWidth = (PANEL_WIDTH - 30) / 2;

        applyButton = Button.builder(Component.translatable("gui.fzbe.mod_menu.apply"), b -> sendApply())
                .bounds(panelX + 10, buttonY, halfWidth, 20).build();
        resetButton = Button.builder(Component.translatable("gui.fzbe.mod_menu.reset"), b -> sendReset())
                .bounds(panelX + 20 + halfWidth, buttonY, halfWidth, 20).build();
        addRenderableWidget(applyButton);
        addRenderableWidget(resetButton);

        updateButtonStates();
    }

    private void scroll(int delta) {
        scrollOffset = Mth.clamp(scrollOffset + delta, 0, maxScroll);
        updateButtonStates();
    }

    private void updateButtonStates() {
        if (upButton != null) upButton.active = scrollOffset > 0;
        if (downButton != null) downButton.active = scrollOffset < maxScroll;
        if (applyButton != null) applyButton.active = !awaitingServer && hasChanges();
        if (resetButton != null) resetButton.active = !awaitingServer && GunStatHelper.hasAnyUpgrade(getGun());
    }

    private boolean hasChanges() {
        for (String key : statKeys) {
            if (selected(key) != active(key)) return true;
        }
        return false;
    }

    private void sendApply() {
        if (awaitingServer || getGun().isEmpty()) return;
        Map<String, Integer> absolute = new HashMap<>();
        for (String key : statKeys) absolute.put(key, selected(key));
        PacketHandler.INSTANCE.sendToServer(new PacketFzbeStat(inventorySlot, gunId, absolute, false));
        awaitingServer = true;
        awaitTicks = 0;
        updateButtonStates();
    }

    private void sendReset() {
        if (awaitingServer || getGun().isEmpty()) return;
        PacketHandler.INSTANCE.sendToServer(new PacketFzbeStat(inventorySlot, gunId, new HashMap<>(), true));
        pending.clear();
        awaitingServer = true;
        awaitTicks = 0;
        updateButtonStates();
    }

    public void onServerConfirmed() {
        pending.clear();
        awaitingServer = false;
        awaitTicks = 0;
        updateButtonStates();
    }

    @Override
    public void tick() {
        super.tick();
        if (getGun().isEmpty()) {
            onClose();
            return;
        }
        if (awaitingServer && ++awaitTicks > 60) {
            awaitingServer = false;
        }
        updateButtonStates();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 1) Сначала super: он вызывает наш (пустой) renderBackground и рисует виджеты-кнопки
        super.render(g, mouseX, mouseY, partialTick);

        // 2) Теперь рисуем панель ПОВЕРХ — её ничто не перекроет
        g.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + panelHeight, 0xF0101014);
        g.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 1, 0xFF5A5A7A);
        g.fill(panelX, panelY + panelHeight - 1, panelX + PANEL_WIDTH, panelY + panelHeight, 0xFF5A5A7A);

        ItemStack gun = getGun();
        Component label = Component.translatable("gui.fzbe.mod_menu.gun_label");
        g.drawString(font, label, panelX + 10, panelY + 9, 0xFFAAAAAA, false);
        int nameX = panelX + 10 + font.width(label) + 4;
        int nameWidth = panelX + PANEL_WIDTH - 10 - nameX;
        drawMarquee(g, gun.isEmpty() ? Component.translatable("gui.fzbe.mod_menu.no_gun") : gun.getHoverName(),
                nameX, panelY + 9, nameWidth, 0xFFFFFFFF);

        // Строки
        for (int i = 0; i < visibleRows; i++) {
            int index = scrollOffset + i;
            if (index >= statKeys.size()) break;
            int rowY = listTop + i * ROW_HEIGHT;
            if (mouseX >= panelX + 8 && mouseX <= contentRight && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 2) {
                g.fill(panelX + 8, rowY, contentRight, rowY + ROW_HEIGHT - 2, 0x30FFFFFF);
            }
            drawStatRow(g, statKeys.get(index), panelX + 10, rowY + 4);
        }

        // Полоса прокрутки
        if (maxScroll > 0) {
            int trackX = panelX + PANEL_WIDTH - 10;
            g.fill(trackX, listTop, trackX + SCROLLBAR_WIDTH, listBottom, 0x40FFFFFF);
            int thumbHeight = Math.max(12, (listBottom - listTop) * visibleRows / statKeys.size());
            int thumbY = listTop + (int) ((listBottom - listTop - thumbHeight) * (scrollOffset / (float) maxScroll));
            g.fill(trackX, thumbY, trackX + SCROLLBAR_WIDTH, thumbY + thumbHeight, 0xFF8A8AB0);
        }

        int hintY = panelY + panelHeight - 54;
        g.drawString(font, Component.translatable("gui.fzbe.mod_menu.hint_scroll"), panelX + 10, hintY, 0xFF888888, false);
        g.drawString(font, Component.translatable("gui.fzbe.mod_menu.hint_modifiers"), panelX + 10, hintY + 11, 0xFF888888, false);
        if (awaitingServer) {
            g.drawString(font, Component.translatable("gui.fzbe.mod_menu.waiting"), panelX + 10, hintY + 22, 0xFFFFAA00, false);
        }

        // 3) Кнопки перерисовываем поверх панели (панель их не задевает, но на всякий случай)
        if (upButton != null) upButton.render(g, mouseX, mouseY, partialTick);
        if (downButton != null) downButton.render(g, mouseX, mouseY, partialTick);
        if (applyButton != null) applyButton.render(g, mouseX, mouseY, partialTick);
        if (resetButton != null) resetButton.render(g, mouseX, mouseY, partialTick);
    }

    private void drawStatRow(GuiGraphics g, String key, int x, int y) {
        var def = GunStatHelper.STATS.get(key);
        String name = Component.translatable(def.translationKey()).getString();
        int act = active(key);
        int sel = selected(key);

        g.drawString(font, name, x, y, 0xFFDDDDDD, false);

        String valueText;
        int color;
        if (sel == act) {
            valueText = act + "%";
            color = act == 0 ? 0xFF999999 : 0xFF55FF55;
        } else {
            int diff = sel - act;
            valueText = act + "→" + sel + "% (" + (diff > 0 ? "+" : "") + diff + ")";
            color = diff > 0 ? 0xFF55FF55 : 0xFFFF7777;
        }
        g.drawString(font, valueText, contentRight - font.width(valueText), y, color, false);
    }

    private void drawMarquee(GuiGraphics g, Component text, int x, int y, int width, int color) {
        if (width <= 4) return;
        String s = text.getString();
        if (font.width(s) <= width) {
            g.drawString(font, s, x, y, color, false);
            return;
        }
        String looped = s + "   •   ";
        int loopWidth = font.width(looped);
        int offset = (int) ((System.currentTimeMillis() / 40) % loopWidth);
        g.enableScissor(x, y - 1, x + width, y + font.lineHeight + 1);
        g.drawString(font, looped, x - offset, y, color, false);
        g.drawString(font, looped, x - offset + loopWidth, y, color, false);
        g.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) {
            String key = statKeys.get(row);
            int step = hasControlDown() ? 100 : hasShiftDown() ? 10 : 1;
            int newValue = GunStatHelper.clampPercent(selected(key) + (int) Math.signum(delta) * step);
            if (newValue == active(key)) pending.remove(key);
            else pending.put(key, newValue);
            updateButtonStates();
            return true;
        }
        if (maxScroll > 0 && mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH
                && mouseY >= panelY && mouseY <= panelY + panelHeight) {
            scroll(delta > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    /** Клик по строке: ЛКМ +1, ПКМ -1 (с Shift/Ctrl — крупный шаг), СКМ — сброс характеристики до 0 */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && (button == 0 || button == 1 || button == 2)) {
            String key = statKeys.get(row);
            int newValue;
            if (button == 2) {
                // СКМ: сброс конкретной характеристики до нуля
                newValue = 0;
            } else {
                int step = hasControlDown() ? 100 : hasShiftDown() ? 10 : 1;
                int dir = button == 0 ? 1 : -1;
                newValue = GunStatHelper.clampPercent(selected(key) + dir * step);
            }
            if (newValue == active(key)) pending.remove(key);
            else pending.put(key, newValue);
            updateButtonStates();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < panelX + 8 || mouseX > contentRight) return -1;
        if (mouseY < listTop || mouseY >= listTop + visibleRows * ROW_HEIGHT) return -1;
        int index = scrollOffset + (int) ((mouseY - listTop) / ROW_HEIGHT);
        return index < statKeys.size() ? index : -1;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 265) { scroll(-1); return true; }
        if (keyCode == 264) { scroll(1); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}