package com.fzbe.client;

import com.fzbe.client.screen.ComparisonScreen;
import com.mojang.brigadier.CommandDispatcher;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "fzbe", value = Dist.CLIENT)
public class ClientEvents {
    private static float displayedStamina = 100f;

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("fzbe")
            .then(Commands.literal("gui")
                .executes(context -> {
                    Minecraft.getInstance().setScreen(new TestGuiScreen());
                    return 1;
                })
            )
        );
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Меню модификаций (K)
        if (KeyBindings.OPEN_MENU.consumeClick()) {
            ItemStack gun = mc.player.getMainHandItem();
            if (!gun.isEmpty() && gun.getItem() instanceof IGun) {
                mc.setScreen(new TestGuiScreen());
            } else {
                mc.player.displayClientMessage(Component.translatable("gui.fzbe.mod_menu.no_gun"), true);
            }
        }

        // Меню сравнения характеристик (J)
        if (KeyBindings.COMPARE_MENU.consumeClick()) {
            mc.setScreen(new ComparisonScreen());
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!isKord(mc.player.getMainHandItem())) return;

        float targetStamina = ClientHeatData.getStamina();
        boolean exhausted = ClientHeatData.isExhausted();
        int cooldown = ClientHeatData.getCooldown();
        displayedStamina = Mth.lerp(0.1f, displayedStamina, targetStamina);

        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int barWidth = 100, barHeight = 5;
        int x = (screenWidth - barWidth) / 2;
        int y = screenHeight - 60;

        GuiGraphics gui = event.getGuiGraphics();
        gui.fill(x - 1, y - 1, x + barWidth + 1, y + barHeight + 1, 0x80000000);

        int color;
        if (exhausted) color = 0xFFFF2222;
        else if (displayedStamina < 30) color = 0xFFFFAA00;
        else color = 0xFF55FF55;

        int fillWidth = (int) ((displayedStamina / 100f) * barWidth);
        if (fillWidth > 0) {
            gui.fill(x, y, x + fillWidth, y + barHeight, color);
            gui.fill(x, y, x + fillWidth, y + 1, 0x55FFFFFF);
        }

        Component text;
        int textColor = 0xFFFFFF;
        if (exhausted && cooldown > 0) {
            text = Component.translatable("gui.fzbe.kord.rest", cooldown);
            textColor = 0xFF5555;
        } else {
            text = Component.literal((int) displayedStamina + "%");
        }
        gui.drawString(mc.font, text, x + barWidth + 5, y - 2, textColor);
    }

    private static boolean isKord(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IGun)) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && "fzbe:kord".equals(tag.getString("GunId"));
    }
}