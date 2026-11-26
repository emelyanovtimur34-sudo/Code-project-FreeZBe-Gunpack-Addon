package com.fzbe.event;

import com.fzbe.network.PacketHandler;
import com.fzbe.network.SyncHeatPacket;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.item.IGun;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = "fzbe", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class KordHeatHandler {

    private static final String KORD_GUN_ID = "fzbe:kord";
    private static final float MAX_STAMINA = 100f;
    private static final int COOLDOWN_SECONDS = 10;

    private static final int TICK_INTERVAL = 5;
    private static final float MIN_DELTA = 0.05f;

    private static final float DRAIN_PER_SHOT = 3.0f;
    private static final float DRAIN_SPRINT = 1.125f;
    private static final float DRAIN_JUMP = 5.0f;
    private static final float DRAIN_HOLD = 0.45f;

    private static final float REGEN_IDLE = 0.5f;
    private static final float REGEN_LYING = 1.125f;

    private static final String TAG_STAMINA = "KordStamina";
    private static final String TAG_EXHAUSTED = "KordExhausted";
    private static final String TAG_COOLDOWN_END = "KordCooldownEnd";

    private static float getStamina(Player player) {
        return player.getPersistentData().getFloat(TAG_STAMINA);
    }

    private static boolean isExhausted(Player player) {
        return player.getPersistentData().getBoolean(TAG_EXHAUSTED);
    }

    private static boolean isInCooldown(Player player) {
        return System.currentTimeMillis() < player.getPersistentData().getLong(TAG_COOLDOWN_END);
    }

    private static boolean isLying(Player player) {
        Pose pose = player.getPose();
        return pose == Pose.SWIMMING || pose == Pose.SLEEPING;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide() || isInCooldown(player)) return;
        if (isLying(player)) return;

        ItemStack mainHand = player.getMainHandItem();
        if (!isKord(mainHand)) return;

        float current = getStamina(player);
        float newStamina = Math.max(current - DRAIN_JUMP, 0);
        if (newStamina <= 0 && !isExhausted(player)) {
            triggerExhaustion(player);
        } else {
            updateStamina(player, newStamina, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) return;
        Player player = event.player;
        if (player.tickCount % TICK_INTERVAL != 0) return;

        float current = getStamina(player);

        // 1. Логика кулдауна
        if (isInCooldown(player)) {
            long now = System.currentTimeMillis();
            long end = player.getPersistentData().getLong(TAG_COOLDOWN_END);
            int secondsLeft = (int) Math.ceil((end - now) / 1000.0);

            if (isKord(player.getMainHandItem())) forceSwitchFromKord(player);

            float regen = isLying(player) ? REGEN_LYING : REGEN_IDLE;
            updateStamina(player, Math.min(current + regen, MAX_STAMINA), true);
            sync(player, getStamina(player), true, secondsLeft);
            return;
        }

        // 2. Кулдаун закончился
        if (isExhausted(player)) {
            player.getPersistentData().putBoolean(TAG_EXHAUSTED, false);
            player.getPersistentData().putLong(TAG_COOLDOWN_END, 0L);
            sync(player, current, false, 0);
        }

        // 3. Обычная логика
        ItemStack mainHand = player.getMainHandItem();
        if (isKord(mainHand)) {
            handleMainHandHeat(player);
        } else {
            float regen = isLying(player) ? REGEN_LYING : REGEN_IDLE;
            updateStamina(player, current + regen, false);
        }
    }

    private static void handleMainHandHeat(Player player) {
        float current = getStamina(player);

        if (isLying(player)) {
            updateStamina(player, Math.min(current + REGEN_LYING, MAX_STAMINA), false);
            return;
        }

        if (player.isSprinting()) {
            float newStamina = Math.max(current - DRAIN_SPRINT, 0);
            if (newStamina <= 0 && !isExhausted(player)) triggerExhaustion(player);
            else updateStamina(player, newStamina, false);
        } else {
            float newStamina = Math.max(current - DRAIN_HOLD, 0);
            if (newStamina <= 0 && !isExhausted(player)) triggerExhaustion(player);
            else updateStamina(player, newStamina, false);
        }
    }

    @SubscribeEvent
    public static void onGunReload(GunReloadEvent event) {
        if (!isKord(event.getGunItemStack())) return;
        if (event.getEntity() instanceof Player player) {
            // Если игрок в кулдауне — блокируем перезарядку
            if (isInCooldown(player)) {
                event.setCanceled(true);
                return;
            }
            // Если стамина на нуле, но кулдаун ещё не сработал — запускаем кулдаун и отменяем
            if (getStamina(player) <= 0 && !isExhausted(player)) {
                triggerExhaustion(player);
                event.setCanceled(true);
            }
            // В остальных случаях перезарядка работает как обычно
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGunFire(GunFireEvent event) {
        if (event.getLogicalSide().isClient() || !isKord(event.getGunItemStack())) return;
        if (!(event.getShooter() instanceof Player player)) return;

        if (isExhausted(player) || isInCooldown(player) || getStamina(player) <= 0) {
            event.setCanceled(true);
            return;
        }

        float current = getStamina(player);
        float newStamina = Math.max(current - DRAIN_PER_SHOT, 0);

        if (newStamina <= 0) {
            triggerExhaustion(player);
        } else {
            updateStamina(player, newStamina, false);
        }
    }

    private static void triggerExhaustion(Player player) {
        player.getPersistentData().putFloat(TAG_STAMINA, 0f);
        player.getPersistentData().putBoolean(TAG_EXHAUSTED, true);
        player.getPersistentData().putLong(TAG_COOLDOWN_END, System.currentTimeMillis() + (COOLDOWN_SECONDS * 1000L));

        forceSwitchFromKord(player);
        awardAdvancement(player, "exhausted", "reached_zero_stamina");
        sync(player, 0f, true, COOLDOWN_SECONDS);
    }

    private static void updateStamina(Player player, float newValue, boolean force) {
        float clamped = Math.max(0, Math.min(newValue, MAX_STAMINA));
        float old = getStamina(player);

        if (!force && Math.abs(clamped - old) < MIN_DELTA) return;

        player.getPersistentData().putFloat(TAG_STAMINA, clamped);
        sync(player, clamped, isExhausted(player), 0);
    }

    private static void forceSwitchFromKord(Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        int current = player.getInventory().selected;
        for (int i = 0; i < 9; i++) {
            if (i != current && !isKord(player.getInventory().getItem(i))) {
                player.getInventory().selected = i;
                sp.connection.send(new ClientboundSetCarriedItemPacket(i));
                return;
            }
        }
        player.drop(player.getMainHandItem().copy(), false);
        player.getInventory().setItem(current, ItemStack.EMPTY);
        sp.connection.send(new ClientboundContainerSetSlotPacket(sp.inventoryMenu.containerId, sp.inventoryMenu.incrementStateId(), 36 + current, ItemStack.EMPTY));
        awardAdvancement(player, "heavy_burden", "forced_drop_kord");
    }

    private static void sync(Player player, float stamina, boolean exhausted, int cooldown) {
        if (player instanceof ServerPlayer sp) {
            PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> sp), new SyncHeatPacket(stamina, exhausted, cooldown));
        }
    }

    private static void awardAdvancement(Player player, String name, String criterion) {
        if (player instanceof ServerPlayer sp && sp.getServer() != null) {
            var adv = sp.getServer().getAdvancements().getAdvancement(new ResourceLocation("fzbe", name));
            if (adv != null) sp.getAdvancements().award(adv, criterion);
        }
    }

    private static boolean isKord(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IGun && stack.hasTag() && KORD_GUN_ID.equals(stack.getTag().getString("GunId"));
    }
}