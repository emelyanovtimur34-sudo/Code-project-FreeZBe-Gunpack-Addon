package com.fzbe.compat.jei;

import com.fzbe.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class SawingJeiCategory extends AbstractRecipeCategory<SawingJeiRecipe> {

    public static final int WIDTH = 140;
    public static final int HEIGHT = 80;

    private final IDrawable background;

    public SawingJeiCategory(IGuiHelper helper) {
        super(
            SawingJeiPlugin.SAWING_TYPE,
            Component.translatable("jei.fzbe.sawing"),   // ← локализация вместо literal
            helper.createDrawableItemStack(new ItemStack(ModItems.SAWING_TABLE.get())),
            WIDTH, HEIGHT
        );
        this.background = helper.createBlankDrawable(WIDTH, HEIGHT);
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SawingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 28)
               .addItemStack(recipe.getInputGun());

        builder.addSlot(RecipeIngredientRole.CATALYST, 30, 28)
               .addItemStack(new ItemStack(ModItems.HACKSAW.get()));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 85, 28)
               .addItemStack(recipe.getOutputGun());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 110, 28)
               .addItemStack(recipe.getWaste());
    }

    @Override
    public void draw(SawingJeiRecipe recipe, IRecipeSlotsView slotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {

        Minecraft mc = Minecraft.getInstance();

        // ===== Текст действия по центру сверху (локализация) =====
        Component action = Component.translatable(recipe.getActionKey());
        int actionWidth = mc.font.width(action);
        int actionX = (WIDTH - actionWidth) / 2;
        guiGraphics.drawString(mc.font, action, actionX, 6, 0xFF202020, false);

        // ===== Стрелка между пилой и выходом =====
        int x = 58;
        int y = 37;
        guiGraphics.fill(x, y, x + 14, y + 2, 0xFF404040);
        guiGraphics.fill(x + 14, y - 4, x + 15, y + 6, 0xFF404040);
        guiGraphics.fill(x + 15, y - 3, x + 16, y + 5, 0xFF404040);
        guiGraphics.fill(x + 16, y - 2, x + 17, y + 4, 0xFF404040);
        guiGraphics.fill(x + 17, y - 1, x + 18, y + 3, 0xFF404040);
        guiGraphics.fill(x + 18, y,     x + 19, y + 2, 0xFF404040);

        // ===== Надпись под лобзиком (локализация) =====
        boolean left = recipe.getSawSide() == SawingJeiRecipe.SawSide.LEFT;
        Component sawLabel = Component.translatable(
            left ? "jei.fzbe.sawing.saw_left" : "jei.fzbe.sawing.saw_right");

        int sawSlotX = 30; // слот лобзика
        int labelWidth = mc.font.width(sawLabel);
        int labelX = sawSlotX + 8 - labelWidth / 2;
        guiGraphics.drawString(mc.font, sawLabel, labelX, 50, 0xFF606060, false);
    }
}