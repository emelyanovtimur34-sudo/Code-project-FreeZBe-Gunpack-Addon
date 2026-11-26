package com.fzbe.registry;

import com.fzbe.FzbeMod;
import com.fzbe.menu.SawingMenu;
import com.fzbe.menu.UpgradeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, FzbeMod.MOD_ID);

    public static final RegistryObject<MenuType<SawingMenu>> SAWING_MENU =
        MENUS.register("sawing_table", () -> IForgeMenuType.create(
            (windowId, inv, data) -> {
                BlockPos pos = data.readBlockPos();
                return new SawingMenu(windowId, inv, inv.player.level(), pos);
            }
        ));

    public static final RegistryObject<MenuType<UpgradeMenu>> UPGRADE_MENU =
        MENUS.register("upgrade_table", () -> IForgeMenuType.create(
            (windowId, inv, data) -> {
                BlockPos pos = data.readBlockPos();
                // Передаем inv.player без приведения типов
                return new UpgradeMenu(windowId, inv, inv.player, inv.player.level(), pos);
            }
        ));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}