package com.fzbe.event;

import com.fzbe.FzbeMod;
import com.fzbe.registry.ModItems;
import com.tacz.guns.api.item.IGun;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = FzbeMod.MOD_ID)
public class InventoryTriggerHandler {

    private static final int CHECK_INTERVAL = 20; // раз в секунду

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        if (event.player.tickCount % CHECK_INTERVAL != 0) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        ItemStack chargedParticle = ItemStack.EMPTY;   // <-- реальный стак с NBT
        Set<String> foundGunIds = new HashSet<>();
        ItemStack firstGun = ItemStack.EMPTY;

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;

            // Заряженная частица — сохраняем сам стак, а не флаг
            if (stack.is(ModItems.CHARGED_PARTICLE.get())
                && stack.hasTag()
                && stack.getTag().getBoolean("ChargedCreeperDrop")) {
                chargedParticle = stack;
            }

            // Оружие
            if (stack.getItem() instanceof IGun) {
                CompoundTag tag = stack.getTag();
                if (tag != null && tag.contains("GunId")) {
                    String gunId = tag.getString("GunId");
                    if (gunId.startsWith("fzbe:")) {
                        foundGunIds.add(gunId);
                        if (firstGun.isEmpty()) firstGun = stack;
                    }
                }
            }
        }

        // Триггер "любое оружие"
        if (!firstGun.isEmpty()) {
            FzbeMod.ANY_GUN_OBTAINED.trigger(player, firstGun);
        }

        // Триггер "конкретное оружие" — для каждого найденного
        for (String gunId : foundGunIds) {
            FzbeMod.GUN_OBTAINED.trigger(player, gunId);
        }

        // Триггер "заряженная частица" — передаём РЕАЛЬНЫЙ стак с NBT
        if (!chargedParticle.isEmpty()) {
            FzbeMod.CHARGED_PARTICLE_PICKUP.trigger(player, chargedParticle);
        }
    }
}