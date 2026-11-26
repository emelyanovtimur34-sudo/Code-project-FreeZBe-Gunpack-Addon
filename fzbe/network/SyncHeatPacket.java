package com.fzbe.network;

import com.fzbe.client.ClientHeatData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncHeatPacket {
    private final float stamina;
    private final boolean exhausted;
    private final int cooldownSeconds;

    public SyncHeatPacket(float stamina, boolean exhausted, int cooldownSeconds) {
        this.stamina = stamina;
        this.exhausted = exhausted;
        this.cooldownSeconds = cooldownSeconds;
    }

    public SyncHeatPacket(FriendlyByteBuf buf) {
        this.stamina = buf.readFloat();
        this.exhausted = buf.readBoolean();
        this.cooldownSeconds = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(stamina);
        buf.writeBoolean(exhausted);
        buf.writeInt(cooldownSeconds);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientHeatData.setStamina(stamina, exhausted, cooldownSeconds));
        ctx.get().setPacketHandled(true);
    }
}