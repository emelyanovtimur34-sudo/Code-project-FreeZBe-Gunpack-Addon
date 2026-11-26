package com.fzbe.registry;

import com.fzbe.FzbeMod;
import com.fzbe.item.HacksawItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, FzbeMod.MOD_ID);

    // Лобзик
    public static final RegistryObject<Item> HACKSAW =
        ITEMS.register("hacksaw", HacksawItem::new);

    // Заряженная частица
    public static final RegistryObject<Item> CHARGED_PARTICLE =
        ITEMS.register("charged_particle", () -> new Item(new Item.Properties()));

    // Верстак для распила
    public static final RegistryObject<Item> SAWING_TABLE =
        ITEMS.register("sawing_table", () -> new BlockItem(ModBlocks.SAWING_TABLE.get(), new Item.Properties()));

    // Верстак модернизации
    public static final RegistryObject<Item> UPGRADE_TABLE =
        ITEMS.register("upgrade_table", () -> new BlockItem(ModBlocks.UPGRADE_TABLE.get(), new Item.Properties()));

    // === ИНСТРУМЕНТЫ ДЛЯ АПГРЕЙДА ===
    public static final RegistryObject<Item> TOOL_BASIC =
        ITEMS.register("tool_basic", () -> new Item(new Item.Properties().stacksTo(1)));
    
    public static final RegistryObject<Item> TOOL_ADVANCED =
        ITEMS.register("tool_advanced", () -> new Item(new Item.Properties().stacksTo(1)));
    
    public static final RegistryObject<Item> TOOL_PRO =
        ITEMS.register("tool_pro", () -> new Item(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}