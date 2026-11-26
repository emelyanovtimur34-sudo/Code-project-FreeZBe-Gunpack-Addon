package com.fzbe.compat.jei;

import net.minecraft.world.item.ItemStack;

public class SawingJeiRecipe {

    public enum SawSide { LEFT, RIGHT }

    private final ItemStack inputGun;
    private final ItemStack outputGun;
    private final ItemStack waste;
    private final SawSide sawSide;
    private final String actionKey;

    public SawingJeiRecipe(ItemStack inputGun, ItemStack outputGun, ItemStack waste,
                           SawSide sawSide, String actionKey) {
        this.inputGun = inputGun;
        this.outputGun = outputGun;
        this.waste = waste;
        this.sawSide = sawSide;
        this.actionKey = actionKey;
    }

    public ItemStack getInputGun()  { return inputGun; }
    public ItemStack getOutputGun() { return outputGun; }
    public ItemStack getWaste()     { return waste; }
    public SawSide getSawSide()     { return sawSide; }
    public String getActionKey()    { return actionKey; }
}