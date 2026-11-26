package com.fzbe.compat.jei;

import com.fzbe.FzbeMod;
import com.fzbe.registry.ModItems;
import com.fzbe.sawing.SawingRecipe;
import com.fzbe.sawing.SawingRecipeManager;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class SawingJeiPlugin implements IModPlugin {

    public static final ResourceLocation PLUGIN_UID =
        new ResourceLocation(FzbeMod.MOD_ID, "jei_plugin");

    public static final RecipeType<SawingJeiRecipe> SAWING_TYPE =
        RecipeType.create(FzbeMod.MOD_ID, "sawing", SawingJeiRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
            new SawingJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<SawingJeiRecipe> recipes = new ArrayList<>();

        for (SawingRecipe recipe : SawingRecipeManager.RECIPES) {
            // Берем готовый ItemStack входа (с правильным NBT)
            ItemStack inputStack = recipe.inputStack;
            
            // Берем готовый ItemStack выхода
            ItemStack outputStack = recipe.output; 
            
            ItemStack waste = recipe.waste;

            SawingJeiRecipe.SawSide side = recipe.isLeftSide ? 
                SawingJeiRecipe.SawSide.LEFT : SawingJeiRecipe.SawSide.RIGHT;

            recipes.add(new SawingJeiRecipe(inputStack, outputStack, waste, side, recipe.actionKey));
        }

        registration.addRecipes(SAWING_TYPE, recipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
            new ItemStack(ModItems.SAWING_TABLE.get()), SAWING_TYPE);
    }
}