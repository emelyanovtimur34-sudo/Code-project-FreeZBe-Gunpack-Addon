package com.fzbe.menu;

import com.fzbe.FzbeMod;
import com.fzbe.registry.ModBlocks;
import com.fzbe.registry.ModMenus;
import com.fzbe.sawing.SawingRecipe;
import com.fzbe.sawing.SawingRecipeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SawingMenu extends AbstractContainerMenu {

    private final Container inputSlots  = new SimpleContainer(3);
    private final Container outputSlots = new SimpleContainer(3);
    private final Level level;
    private final BlockPos pos;

    public SawingMenu(int id, Inventory playerInventory, Level level, BlockPos pos) {
        super(ModMenus.SAWING_MENU.get(), id);
        this.level = level;
        this.pos = pos;

        this.addSlot(new Slot(this.inputSlots, 0, 13, 89));
        this.addSlot(new Slot(this.inputSlots, 1, 35, 89) {
            @Override public boolean mayPlace(ItemStack stack) { return getUniversalId(stack) != null; }
        });
        this.addSlot(new Slot(this.inputSlots, 2, 57, 89));

        this.addSlot(new Slot(this.outputSlots, 0, 101, 89) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        this.addSlot(new Slot(this.outputSlots, 1, 123, 89) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        this.addSlot(new Slot(this.outputSlots, 2, 145, 89) { @Override public boolean mayPlace(ItemStack s) { return false; } });

        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 146 + row * 18));
        for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 204));
    }

    public static String getGunId(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.toString().equals("tacz:modern_kinetic_gun")) return null;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("GunId")) return null;
        return tag.getString("GunId");
    }

    public static String getUniversalId(ItemStack stack) {
        if (stack.isEmpty()) return null;

        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        String defaultId = key != null ? key.toString() : "minecraft:air";

        CompoundTag tag = stack.getTag();
        if (tag == null) return defaultId;

        if (tag.contains("GunId")) return tag.getString("GunId");
        if (tag.contains("AttachmentId")) return tag.getString("AttachmentId");

        if (tag.contains("tag")) {
            CompoundTag inner = tag.getCompound("tag");
            if (inner.contains("GunId")) return inner.getString("GunId");
            if (inner.contains("AttachmentId")) return inner.getString("AttachmentId");
        }

        return defaultId;
    }

    private boolean hasBlockedAttachments(ItemStack item, SawingRecipe recipe) {
        if (!item.hasTag() || recipe.blockedAttachments.isEmpty()) return false;
        CompoundTag tag = item.getTag();
        for (String blockedSlot : recipe.blockedAttachments) {
            if (tag.contains(blockedSlot)) {
                CompoundTag slotTag = tag.getCompound(blockedSlot);
                if (slotTag.contains("tag") && slotTag.getCompound("tag").contains("AttachmentId")) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isBlockedByAttachments() {
        ItemStack item = inputSlots.getItem(1);
        String itemId = getUniversalId(item);
        if (itemId == null) return false;

        String leftId = inputSlots.getItem(0).isEmpty() ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(inputSlots.getItem(0).getItem()).toString();
        String rightId = inputSlots.getItem(2).isEmpty() ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(inputSlots.getItem(2).getItem()).toString();

        for (SawingRecipe recipe : SawingRecipeManager.RECIPES) {
            if (!recipe.inputGunId.equals(itemId)) continue;

            if (recipe.isLeftSide && recipe.toolItemId.equals(leftId)) {
                if (hasBlockedAttachments(item, recipe)) return true;
            }
            if (!recipe.isLeftSide && recipe.toolItemId.equals(rightId)) {
                if (hasBlockedAttachments(item, recipe)) return true;
            }
        }
        return false;
    }

    public SawingRecipe findRecipe(ItemStack item, ItemStack toolLeft, ItemStack toolRight) {
        String itemId = getUniversalId(item);
        if (itemId == null) return null;

        String leftId = toolLeft.isEmpty() ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(toolLeft.getItem()).toString();
        String rightId = toolRight.isEmpty() ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(toolRight.getItem()).toString();

        for (SawingRecipe recipe : SawingRecipeManager.RECIPES) {
            if (!recipe.inputGunId.equals(itemId)) continue;

            if (recipe.isLeftSide && recipe.toolItemId.equals(leftId)) {
                if (!hasBlockedAttachments(item, recipe)) return recipe;
            }
            if (!recipe.isLeftSide && recipe.toolItemId.equals(rightId)) {
                if (!hasBlockedAttachments(item, recipe)) return recipe;
            }
        }
        return null;
    }

    public boolean canSaw() {
        ItemStack item = inputSlots.getItem(1);
        SawingRecipe recipe = findRecipe(item, inputSlots.getItem(0), inputSlots.getItem(2));
        return recipe != null && isOutputEmpty();
    }

    private boolean isOutputEmpty() {
        return outputSlots.getItem(0).isEmpty() && outputSlots.getItem(1).isEmpty() && outputSlots.getItem(2).isEmpty();
    }

    public void doSaw(Player player) {
        if (!canSaw()) return;
        ItemStack item = inputSlots.getItem(1);
        SawingRecipe recipe = findRecipe(item, inputSlots.getItem(0), inputSlots.getItem(2));
        if (recipe == null) return;

        ItemStack result = recipe.output.copy();
        CompoundTag originalTag = item.getTag();

        if (originalTag != null) {
            CompoundTag newTag = originalTag.copy();
            if (result.hasTag() && result.getTag().contains("GunId")) {
                newTag.putString("GunId", result.getTag().getString("GunId"));
            }
            if (result.hasTag() && result.getTag().contains("AttachmentId")) {
                newTag.putString("AttachmentId", result.getTag().getString("AttachmentId"));
            }
            result.setTag(newTag);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            boolean isGun = item.hasTag() && item.getTag().contains("GunId");
            FzbeMod.SAWING_TRIGGER.trigger(serverPlayer, isGun);
        }

        inputSlots.setItem(1, ItemStack.EMPTY);
        outputSlots.setItem(0, result);
        if (!recipe.waste.isEmpty()) {
            outputSlots.setItem(1, recipe.waste.copy());
        }

        int toolSlot = recipe.isLeftSide ? 0 : 2;
        ItemStack tool = inputSlots.getItem(toolSlot);
        if (!tool.isEmpty()) {
            if (tool.isDamageableItem()) {
                int newDamage = tool.getDamageValue() + recipe.toolDamage;
                if (newDamage >= tool.getMaxDamage()) {
                    inputSlots.setItem(toolSlot, ItemStack.EMPTY);
                } else {
                    tool.setDamageValue(newDamage);
                    inputSlots.setItem(toolSlot, tool);
                }
            } else {
                tool.shrink(1);
                inputSlots.setItem(toolSlot, tool.isEmpty() ? ItemStack.EMPTY : tool);
            }
        }

        this.broadcastChanges();
    }

    public ItemStack getGunStack() { return inputSlots.getItem(1); }
    public ItemStack getLeftTool() { return inputSlots.getItem(0); }
    public ItemStack getRightTool() { return inputSlots.getItem(2); }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        return this.level.getBlockState(this.pos).is(ModBlocks.SAWING_TABLE.get())
            && player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.inputSlots);
        this.clearContainer(player, this.outputSlots);
    }
}