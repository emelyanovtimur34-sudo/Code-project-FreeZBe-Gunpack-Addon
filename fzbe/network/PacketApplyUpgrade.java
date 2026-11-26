package com.fzbe.network;

import com.fzbe.menu.UpgradeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketApplyUpgrade {
    private final BlockPos pos;
    private final String upgradeId;

    public PacketApplyUpgrade(BlockPos pos, String upgradeId) {
        this.pos = pos;
        this.upgradeId = upgradeId;
    }

    public PacketApplyUpgrade(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.upgradeId = buf.readUtf();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(upgradeId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.containerMenu instanceof UpgradeMenu menu) {
                if (!menu.getPos().equals(pos)) return;
                menu.tryApplyUpgrade(player, upgradeId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}