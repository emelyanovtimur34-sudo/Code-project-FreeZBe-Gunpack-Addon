package com.fzbe.network;

import com.fzbe.client.TestGuiScreen;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketSyncStats {
    private final int inventorySlot;
    private final CompoundTag gunTag;

    public PacketSyncStats(int inventorySlot, CompoundTag gunTag) {
        this.inventorySlot = inventorySlot;
        this.gunTag = gunTag;
    }

    public PacketSyncStats(FriendlyByteBuf buf) {
        this.inventorySlot = buf.readVarInt();
        this.gunTag = buf.readNbt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(inventorySlot);
        buf.writeNbt(gunTag);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> applyClient(inventorySlot, gunTag)));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void applyClient(int slot, CompoundTag tag) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (slot < 0 || slot >= player.getInventory().items.size()) return;

        ItemStack gun = player.getInventory().items.get(slot);
        if (gun.isEmpty()) return;

        gun.setTag(tag == null ? new CompoundTag() : tag.copy());

        // Пересчёт КЛИЕНТСКОГО кэша TACZ (его читает меню Z)
        AttachmentPropertyManager.postChangeEvent(player, gun);

        if (Minecraft.getInstance().screen instanceof TestGuiScreen gui) {
            gui.onServerConfirmed();
        }
    }
}