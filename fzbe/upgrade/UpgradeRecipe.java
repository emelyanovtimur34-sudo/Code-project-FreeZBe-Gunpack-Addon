package com.fzbe.upgrade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public class UpgradeRecipe {
    public final String upgradeId;
    public final String nameKey;
    public final String shortNameKey;
    public final String resultGun;
    public final int toolLevel;
    public final int xpCost;
    public final ItemStack icon;
    public final ResourceLocation iconTexture;
    public final List<ResourceReq> resources;
    public final List<String> requiredPrevious;
    public final List<String> blockedBy;
    public final CompoundTag customNbt;
    public final ResourceLocation previewBefore;
    public final ResourceLocation previewAfter;
    public final boolean alreadyApplied; // <--- НОВОЕ

    public UpgradeRecipe(String upgradeId, String nameKey, String shortNameKey, String resultGun, int toolLevel, int xpCost, ItemStack icon, ResourceLocation iconTexture, List<ResourceReq> resources, List<String> requiredPrevious, List<String> blockedBy, CompoundTag customNbt, ResourceLocation previewBefore, ResourceLocation previewAfter, boolean alreadyApplied) {
        this.upgradeId = upgradeId;
        this.nameKey = nameKey;
        this.shortNameKey = shortNameKey;
        this.resultGun = resultGun;
        this.toolLevel = toolLevel;
        this.xpCost = xpCost;
        this.icon = icon;
        this.iconTexture = iconTexture;
        this.resources = resources;
        this.requiredPrevious = requiredPrevious;
        this.blockedBy = blockedBy;
        this.customNbt = customNbt;
        this.previewBefore = previewBefore;
        this.previewAfter = previewAfter;
        this.alreadyApplied = alreadyApplied;
    }

    public static class ResourceReq {
        public final String itemId;
        public final int count;
        public ResourceReq(String itemId, int count) { this.itemId = itemId; this.count = count; }
    }
}