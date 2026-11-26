package com.fzbe.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;

public class HacksawItem extends SwordItem {
    public HacksawItem() {
        super(Tiers.IRON, 2, -2.8F, new net.minecraft.world.item.Item.Properties());
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(BlockTags.LOGS) 
            || state.is(BlockTags.PLANKS)
            || state.is(BlockTags.WOODEN_FENCES)
            || state.is(BlockTags.FENCE_GATES)
            || state.is(BlockTags.WOODEN_DOORS)
            || state.is(BlockTags.WOODEN_TRAPDOORS)
            || state.is(BlockTags.WOODEN_STAIRS)
            || state.is(BlockTags.WOODEN_SLABS)
            || state.is(BlockTags.WOODEN_BUTTONS)
            || state.is(BlockTags.WOODEN_PRESSURE_PLATES)
            || state.is(BlockTags.SAPLINGS)
            || state.is(BlockTags.STANDING_SIGNS)
            || state.is(BlockTags.WALL_SIGNS)) {
            return Tiers.IRON.getSpeed();
        }
        return super.getDestroySpeed(stack, state);
    }
}