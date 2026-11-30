package com.fzbe.client;

import com.fzbe.network.PacketConvertAmmo;
import com.fzbe.network.PacketHandler;
import com.fzbe.util.AmmoNamespaceCycler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "fzbe", value = Dist.CLIENT)
public final class AmmoConvertClientHandler {
    private static int cooldownTicks = 0;
    private static final int COOLDOWN_TICKS = 5;

    // Обработчик для ситуации, когда GUI ЗАКРЫТ (предмет в руке)
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (Minecraft.getInstance().screen != null) return;
        if (!KeyBindings.CONVERT_AMMO.consumeClick()) return;
        attemptConversion();
    }

    // Обработчик для ситуации, когда GUI ОТКРЫТ (инвентарь, сундук)
    @SubscribeEvent
    public static void onScreenKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() != KeyBindings.CONVERT_AMMO.getKey().getValue()) return;
        
        boolean success = attemptConversion();
        if (success || cooldownTicks > 0) {
             event.setCanceled(true);
        }
    }

    private static boolean attemptConversion() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return false;

        if (cooldownTicks > 0) {
            player.displayClientMessage(Component.translatable("msg.fzbe.ammo_convert.cooldown"), true);
            return true;
        }

        Target target = resolveTarget(mc);
        if (target == null) {
            player.displayClientMessage(Component.translatable("msg.fzbe.ammo_convert.no_target"), true);
            return true;
        }

        ItemStack stack = target.stack;
        if (!AmmoNamespaceCycler.isAmmo(stack)) {
            player.displayClientMessage(Component.translatable("msg.fzbe.ammo_convert.not_ammo"), true);
            return true;
        }

        ResourceLocation currentId = AmmoNamespaceCycler.getAmmoId(stack);
        ResourceLocation nextId = AmmoNamespaceCycler.getNextVariant(currentId);
        if (nextId == null) {
            player.displayClientMessage(Component.translatable("msg.fzbe.ammo_convert.no_variants", currentId), true);
            return true;
        }

        PacketHandler.INSTANCE.sendToServer(new PacketConvertAmmo(
                target.kind, target.slotIndex, stack.getCount(), currentId, nextId));
        cooldownTicks = COOLDOWN_TICKS;
        return true;
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && cooldownTicks > 0) {
            cooldownTicks--;
        }
    }

    private record Target(PacketConvertAmmo.Kind kind, int slotIndex, ItemStack stack) {}

    private static Target resolveTarget(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return null;

        if (mc.screen instanceof AbstractContainerScreen<?> containerScreen) {
            Slot slot = containerScreen.getSlotUnderMouse();
            if (slot != null && slot.hasItem()) {
                return new Target(PacketConvertAmmo.Kind.CONTAINER_SLOT, slot.index, slot.getItem());
            }
            return null;
        }

        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.isEmpty()) {
            return new Target(PacketConvertAmmo.Kind.HOTBAR_HAND, player.getInventory().selected, mainHand);
        }
        return null;
    }
}