package com.fzbe.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1.0";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("fzbe", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    // Отправка пакета конкретному игроку (стандартный способ Forge 1.20.1)
    public static void sendToPlayer(Object msg, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void register() {
        int id = 0;

        // Существующие пакеты — порядок и ID сохранены
        INSTANCE.registerMessage(id++, SyncHeatPacket.class, SyncHeatPacket::toBytes, SyncHeatPacket::new, SyncHeatPacket::handle);
        INSTANCE.registerMessage(id++, PacketSawGun.class, PacketSawGun::toBytes, PacketSawGun::new, PacketSawGun::handle);
        INSTANCE.registerMessage(id++, PacketApplyUpgrade.class, PacketApplyUpgrade::toBytes, PacketApplyUpgrade::new, PacketApplyUpgrade::handle);
        INSTANCE.registerMessage(id++, PacketSyncUpgrades.class, PacketSyncUpgrades::toBytes, PacketSyncUpgrades::new, PacketSyncUpgrades::handle);

        // Система процентов характеристик (FzbeUpgrade*)
        INSTANCE.registerMessage(id++, PacketFzbeStat.class, PacketFzbeStat::toBytes, PacketFzbeStat::new, PacketFzbeStat::handle);
        INSTANCE.registerMessage(id++, PacketSyncStats.class, PacketSyncStats::toBytes, PacketSyncStats::new, PacketSyncStats::handle);

        // Конвертер патронов (по неймспейсу)
        INSTANCE.registerMessage(id++, PacketConvertAmmo.class, PacketConvertAmmo::toBytes, PacketConvertAmmo::new, PacketConvertAmmo::handle);
    }
}