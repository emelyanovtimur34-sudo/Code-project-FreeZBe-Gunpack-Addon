package com.fzbe.network;

import com.fzbe.util.AmmoNamespaceCycler;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketConvertAmmo {
    public enum Kind { CONTAINER_SLOT, HOTBAR_HAND }

    private final Kind kind;
    private final int slotIndex;
    private final int expectedCount;
    private final ResourceLocation expectedCurrentId;
    private final ResourceLocation targetId;

    public PacketConvertAmmo(Kind kind, int slotIndex, int expectedCount, ResourceLocation expectedCurrentId, ResourceLocation targetId) {
        this.kind = kind;
        this.slotIndex = slotIndex;
        this.expectedCount = expectedCount;
        this.expectedCurrentId = expectedCurrentId;
        this.targetId = targetId;
    }

    public PacketConvertAmmo(FriendlyByteBuf buf) {
        this.kind = buf.readEnum(Kind.class);
        this.slotIndex = buf.readVarInt();
        this.expectedCount = buf.readVarInt();
        this.expectedCurrentId = buf.readResourceLocation();
        this.targetId = buf.readResourceLocation();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVarInt(slotIndex);
        buf.writeVarInt(expectedCount);
        buf.writeResourceLocation(expectedCurrentId);
        buf.writeResourceLocation(targetId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ItemStack source = switch (kind) {
                case CONTAINER_SLOT -> {
                    if (player.containerMenu == null || slotIndex < 0 || slotIndex >= player.containerMenu.slots.size())
                        yield ItemStack.EMPTY;
                    yield player.containerMenu.getSlot(slotIndex).getItem();
                }
                case HOTBAR_HAND -> {
                    if (slotIndex < 0 || slotIndex >= player.getInventory().items.size()) yield ItemStack.EMPTY;
                    yield player.getInventory().items.get(slotIndex);
                }
            };

            if (source.isEmpty() || !AmmoNamespaceCycler.isAmmo(source)) return;

            ResourceLocation currentId = AmmoNamespaceCycler.getAmmoId(source);
            if (!currentId.equals(expectedCurrentId)) return; // Рассинхрон

            int count = Math.min(expectedCount, source.getCount());
            if (count <= 0) return;

            // Создаём целевой стак
            ItemStack result = AmmoItemBuilder.create().setId(targetId).setCount(count).build();
            if (result.isEmpty()) return;

            // Применяем
            switch (kind) {
                case CONTAINER_SLOT -> {
                    var slot = player.containerMenu.getSlot(slotIndex);
                    if (source.getCount() == count) {
                        slot.set(result);
                    } else {
                        source.shrink(count);
                        net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(player, result);
                    }
                    slot.setChanged();
                    player.containerMenu.broadcastChanges();
                }
                case HOTBAR_HAND -> {
                    player.getInventory().items.set(slotIndex, result);
                    int menuSlot = 36 + slotIndex;
                    player.connection.send(new ClientboundContainerSetSlotPacket(
                            player.inventoryMenu.containerId,
                            player.inventoryMenu.incrementStateId(),
                            menuSlot,
                            result));
                }
            }

            player.displayClientMessage(
                    Component.translatable("msg.fzbe.ammo_converted", count, currentId, targetId), true);
        });
        ctx.get().setPacketHandled(true);
    }
}