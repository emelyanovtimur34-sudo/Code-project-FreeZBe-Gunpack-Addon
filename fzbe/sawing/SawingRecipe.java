package com.fzbe.sawing;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public class SawingRecipe {
    public final String inputGunId;
    public final ItemStack inputStack; // <--- НОВОЕ ПОЛЕ
    public final String toolItemId;
    public final boolean isLeftSide;
    
    public final ItemStack output;
    public final ItemStack waste;
    public final List<String> blockedAttachments;
    public final int toolDamage;
    public final String actionKey;
    
    public final ResourceLocation previewInput;
    public final ResourceLocation previewOutput;
    public final ResourceLocation overlay;

    public SawingRecipe(String inputGunId, ItemStack inputStack, String toolItemId, boolean isLeftSide,
                        ItemStack output, ItemStack waste, List<String> blockedAttachments, int toolDamage, String actionKey,
                        ResourceLocation previewInput, ResourceLocation previewOutput, ResourceLocation overlay) {
        this.inputGunId = inputGunId;
        this.inputStack = inputStack;
        this.toolItemId = toolItemId;
        this.isLeftSide = isLeftSide;
        this.output = output;
        this.waste = waste;
        this.blockedAttachments = blockedAttachments;
        this.toolDamage = toolDamage;
        this.actionKey = actionKey;
        this.previewInput = previewInput;
        this.previewOutput = previewOutput;
        this.overlay = overlay;
    }
}