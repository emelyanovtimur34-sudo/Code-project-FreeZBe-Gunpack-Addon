package com.fzbe.registry;

import com.fzbe.FzbeMod;
import com.fzbe.block.SawingTableBlock;
import com.fzbe.block.UpgradeTableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, FzbeMod.MOD_ID);

    public static final RegistryObject<Block> SAWING_TABLE =
        BLOCKS.register("sawing_table", () -> new SawingTableBlock(
            BlockBehaviour.Properties.of()
                .strength(2.5f)
                .sound(SoundType.WOOD)
        ));

    public static final RegistryObject<Block> UPGRADE_TABLE =
        BLOCKS.register("upgrade_table", () -> new UpgradeTableBlock(
            BlockBehaviour.Properties.of()
                .strength(2.5f) // Скорость ломания как у верстака
                .sound(SoundType.WOOD) // Звук дерева
                .noOcclusion() // Чтобы не перекрывал грани соседних блоков
        ));

    public static void register(IEventBus bus) { BLOCKS.register(bus); }
}