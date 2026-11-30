package com.fzbe.network;

import com.fzbe.menu.UpgradeMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class PacketSyncUpgrades {

    public static class ResourceRequirement {
        public final ItemStack icon;
        public final int count;
        public ResourceRequirement(ItemStack icon, int count) {
            this.icon = icon;
            this.count = count;
        }
    }

    public static class UpgradeInfo {
        public String id;
        public String name;
        public String shortName;
        public String resultGun;
        public ItemStack icon;
        public ResourceLocation iconTexture;
        public int xpCost;
        public int toolLevel;
        public List<ResourceRequirement> resources;
        public List<String> requiredPrevious;
        public List<String> blockedBy;
        public ResourceLocation previewBefore;
        public ResourceLocation previewAfter;
        public boolean alreadyApplied; // <--- НОВОЕ

        public UpgradeInfo(String id, String name, String shortName, String resultGun, ItemStack icon, ResourceLocation iconTexture, int xpCost, int toolLevel,
                           List<ResourceRequirement> resources, List<String> requiredPrevious, List<String> blockedBy,
                           ResourceLocation previewBefore, ResourceLocation previewAfter, boolean alreadyApplied) {
            this.id = id;
            this.name = name;
            this.shortName = shortName;
            this.resultGun = resultGun;
            this.icon = icon;
            this.iconTexture = iconTexture;
            this.xpCost = xpCost;
            this.toolLevel = toolLevel;
            this.resources = resources;
            this.requiredPrevious = requiredPrevious;
            this.blockedBy = blockedBy;
            this.previewBefore = previewBefore;
            this.previewAfter = previewAfter;
            this.alreadyApplied = alreadyApplied;
        }
    }

    private final List<UpgradeInfo> upgrades;

    public PacketSyncUpgrades(List<UpgradeInfo> upgrades) { this.upgrades = upgrades; }

    public PacketSyncUpgrades(FriendlyByteBuf buf) {
        int size = buf.readInt();
        this.upgrades = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            String id = buf.readUtf();
            String name = buf.readUtf();
            String shortName = buf.readUtf();
            String resultGun = buf.readUtf();
            ItemStack icon = buf.readItem();
            ResourceLocation iconTex = buf.readBoolean() ? buf.readResourceLocation() : null;
            int xpCost = buf.readInt();
            int toolLevel = buf.readInt();

            int resSize = buf.readInt();
            List<ResourceRequirement> resources = new ArrayList<>();
            for (int j = 0; j < resSize; j++) {
                ItemStack resIcon = buf.readItem();
                int count = buf.readInt();
                resources.add(new ResourceRequirement(resIcon, count));
            }

            int prevSize = buf.readInt();
            List<String> prev = new ArrayList<>();
            for (int j = 0; j < prevSize; j++) prev.add(buf.readUtf());

            int blockSize = buf.readInt();
            List<String> blocked = new ArrayList<>();
            for (int j = 0; j < blockSize; j++) blocked.add(buf.readUtf());

            ResourceLocation before = buf.readBoolean() ? buf.readResourceLocation() : null;
            ResourceLocation after = buf.readBoolean() ? buf.readResourceLocation() : null;
            
            boolean alreadyApplied = buf.readBoolean();

            upgrades.add(new UpgradeInfo(id, name, shortName, resultGun, icon, iconTex, xpCost, toolLevel, resources, prev, blocked, before, after, alreadyApplied));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(upgrades.size());
        for (UpgradeInfo info : upgrades) {
            buf.writeUtf(info.id);
            buf.writeUtf(info.name);
            buf.writeUtf(info.shortName);
            buf.writeUtf(info.resultGun);
            buf.writeItem(info.icon);
            buf.writeBoolean(info.iconTexture != null);
            if (info.iconTexture != null) buf.writeResourceLocation(info.iconTexture);
            buf.writeInt(info.xpCost);
            buf.writeInt(info.toolLevel);

            buf.writeInt(info.resources.size());
            for (ResourceRequirement r : info.resources) {
                buf.writeItem(r.icon);
                buf.writeInt(r.count);
            }

            buf.writeInt(info.requiredPrevious.size());
            for (String s : info.requiredPrevious) buf.writeUtf(s);

            buf.writeInt(info.blockedBy.size());
            for (String s : info.blockedBy) buf.writeUtf(s);

            buf.writeBoolean(info.previewBefore != null);
            if (info.previewBefore != null) buf.writeResourceLocation(info.previewBefore);
            buf.writeBoolean(info.previewAfter != null);
            if (info.previewAfter != null) buf.writeResourceLocation(info.previewAfter);
            
            buf.writeBoolean(info.alreadyApplied);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.containerMenu instanceof UpgradeMenu menu) {
                menu.setClientUpgrades(upgrades);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}