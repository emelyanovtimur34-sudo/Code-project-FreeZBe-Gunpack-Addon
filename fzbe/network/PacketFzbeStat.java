package com.fzbe.network;

import com.fzbe.util.GunStatHelper;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class PacketFzbeStat {
    private final int inventorySlot;          // индекс в инвентаре (0..8 для хотбара)
    private final ResourceLocation expectedGunId;
    private final Map<String, Integer> values; // АБСОЛЮТНЫЕ проценты
    private final boolean clearAll;

    public PacketFzbeStat(int inventorySlot, ResourceLocation expectedGunId, Map<String, Integer> values, boolean clearAll) {
        this.inventorySlot = inventorySlot;
        this.expectedGunId = expectedGunId;
        this.values = values;
        this.clearAll = clearAll;
    }

    public PacketFzbeStat(FriendlyByteBuf buf) {
        this.inventorySlot = buf.readVarInt();
        this.expectedGunId = buf.readResourceLocation();
        this.clearAll = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), 32);
        this.values = new HashMap<>();
        for (int i = 0; i < size; i++) {
            String key = buf.readUtf(64);
            int val = buf.readVarInt();
            values.put(key, val);
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(inventorySlot);
        buf.writeResourceLocation(expectedGunId);
        buf.writeBoolean(clearAll);
        buf.writeVarInt(values.size());
        for (Map.Entry<String, Integer> e : values.entrySet()) {
            buf.writeUtf(e.getKey(), 64);
            buf.writeVarInt(e.getValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            if (!player.isCreative() && !player.hasPermissions(2)) {
                player.displayClientMessage(Component.literal("§cУ вас нет прав на использование этой панели!"), false);
                return;
            }

            // Цель должна совпадать с тем, что видел клиент
            if (inventorySlot < 0 || inventorySlot >= player.getInventory().items.size()) return;
            ItemStack gun = player.getInventory().items.get(inventorySlot);
            if (!(gun.getItem() instanceof IGun iGun)) return;
            if (!iGun.getGunId(gun).equals(expectedGunId)) return;

            // Не вмешиваемся в активные действия с оружием
            IGunOperator op = IGunOperator.fromLivingEntity(player);
            if (op.getSynReloadState().getStateType().isReloading() || op.getSynIsBolting()) {
                player.displayClientMessage(Component.translatable("gui.fzbe.mod_menu.busy"), true);
                return;
            }

            if (clearAll) {
                GunStatHelper.clearAllUpgrades(gun);
                player.displayClientMessage(Component.translatable("gui.fzbe.mod_menu.reset_success"), true);
            } else {
                for (Map.Entry<String, Integer> e : values.entrySet()) {
                    if (!GunStatHelper.isValidStat(e.getKey())) continue;
                    GunStatHelper.setStatUpgrade(gun, e.getKey(), GunStatHelper.clampPercent(e.getValue()));
                }
                player.displayClientMessage(Component.translatable("gui.fzbe.mod_menu.apply_success"), true);
            }

            // Пересчёт серверного кэша
            AttachmentPropertyManager.postChangeEvent(player, gun);

            // Обновление слота у клиента (без замены самого стака!)
            int menuSlot = inventorySlot < 9 ? 36 + inventorySlot : inventorySlot;
            player.connection.send(new ClientboundContainerSetSlotPacket(
                    player.inventoryMenu.containerId,
                    player.inventoryMenu.incrementStateId(),
                    menuSlot,
                    gun));

            // Триггер пересчёта клиентского кэша + подтверждение
            PacketHandler.sendToPlayer(new PacketSyncStats(inventorySlot, gun.getOrCreateTag().copy()), player);
        });
        ctx.get().setPacketHandled(true);
    }
}