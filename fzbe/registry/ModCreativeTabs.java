package com.fzbe.registry;

import com.fzbe.FzbeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FzbeMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> FZBE_TAB =
        CREATIVE_MODE_TABS.register("fzbe_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fzbe.tab"))
            .icon(() -> gunStack("fzbe:aks74u", 31, "AUTO"))
            .displayItems((params, output) -> {

                // ===== Инструменты =====
                output.accept(ModItems.HACKSAW.get());
                output.accept(ModItems.TOOL_BASIC.get());
                output.accept(ModItems.TOOL_ADVANCED.get());
                output.accept(ModItems.TOOL_PRO.get());

                // ===== Материалы =====
                output.accept(ModItems.CHARGED_PARTICLE.get());

                // ===== Блоки =====
                output.accept(taczWorkbenchStack("fzbe:workbench"));
                output.accept(ModItems.SAWING_TABLE.get());
                output.accept(ModItems.UPGRADE_TABLE.get());

                // ===== Ножи (LRE) =====
                if (ModList.get().isLoaded("lrtactical")) {
                    output.accept(meleeStack("fzbe:6x4"));
                    output.accept(meleeStack("fzbe:finka"));
                }

                // ===== Пистолеты =====
                output.accept(gunStack("fzbe:gsh18", 18, "SEMI"));
                output.accept(gunStack("fzbe:pb",     8, "SEMI"));

                // ===== Дробовики =====
                output.accept(gunStack("fzbe:izh18_0_0", 1, "SEMI"));
                output.accept(gunStack("fzbe:izh18_1_0", 1, "SEMI"));
                output.accept(gunStack("fzbe:izh18_0_1", 1, "SEMI"));
                output.accept(gunStack("fzbe:izh18_1_1", 1, "SEMI"));
                output.accept(gunStack("fzbe:mc153_0_0", 4, "SEMI"));
                output.accept(gunStack("fzbe:mc153_1_0", 4, "SEMI"));
                output.accept(gunStack("fzbe:mc153_0_1", 4, "SEMI"));
                output.accept(gunStack("fzbe:mc153_1_1", 4, "SEMI"));
                output.accept(gunStack("fzbe:saiga12k", 2, "AUTO"));

                // ===== ПП =====
                output.accept(gunStack("fzbe:pp2000", 20, "AUTO"));
                output.accept(gunStack("fzbe:kiparis", 10, "AUTO"));

                // ===== Автоматы =====
                output.accept(gunStack("fzbe:aks74u", 30, "AUTO"));
                output.accept(gunStack("fzbe:akm", 30, "AUTO")); // <-- ДОБАВЛЕН АКМ

                // ===== Снайперские винтовки =====
                output.accept(gunStack("fzbe:vssk", 5, "SEMI"));
                output.accept(gunStack("fzbe:vss", 10, "AUTO"));

                // ===== Пулемёты =====
                output.accept(gunStack("fzbe:kord",       15, "AUTO"));
                output.accept(gunStack("fzbe:kord_unlim", 15, "AUTO"));

                // ===== Особое =====
                output.accept(gunStack("fzbe:gauss", 5, "SEMI"));

                // ===== Патроны =====
                output.accept(ammoStack("fzbe:127x55"));
                output.accept(ammoStack("fzbe:545x39"));
                output.accept(ammoStack("fzbe:12g"));
                output.accept(ammoStack("fzbe:9x18"));
                output.accept(ammoStack("fzbe:9mm"));
                output.accept(ammoStack("fzbe:127x108"));
                output.accept(ammoStack("fzbe:battery_charger"));
                output.accept(ammoStack("fzbe:9x39"));
                output.accept(ammoStack("fzbe:762x39")); // <-- ДОБАВЛЕН 7.62x39

                // ===== Обвесы: прицелы =====
                output.accept(attachmentStack("fzbe:vssk_scope"));
                output.accept(attachmentStack("fzbe:pso1"));
                output.accept(attachmentStack("fzbe:usp1"));
                output.accept(attachmentStack("fzbe:giperon"));
                output.accept(attachmentStack("fzbe:gauss_scope"));
                output.accept(attachmentStack("fzbe:ekp8"));
                output.accept(attachmentStack("fzbe:cobra_8_18"));
                output.accept(attachmentStack("fzbe:pku2"));
                output.accept(attachmentStack("fzbe:pilad"));

                // ===== Обвесы: дуло =====
                output.accept(attachmentStack("fzbe:aks74u_flash_hider"));
                output.accept(attachmentStack("fzbe:pbs4"));
                output.accept(attachmentStack("fzbe:pb_silencer"));
                output.accept(attachmentStack("fzbe:vss_silencer"));
                output.accept(attachmentStack("fzbe:9x18_silencer"));
                output.accept(attachmentStack("fzbe:9x19_silencer"));
                output.accept(attachmentStack("fzbe:12g_silencer"));

                // ===== Обвесы: приклады и рукояти =====
                output.accept(attachmentStack("fzbe:aks74u_receiver"));
                output.accept(attachmentStack("fzbe:vss_receiver"));
                output.accept(attachmentStack("fzbe:vss_wooden_stock"));
                output.accept(attachmentStack("fzbe:vss_wooden_blue_tape_stock"));
                output.accept(attachmentStack("fzbe:vss_tactical_stock"));
                output.accept(attachmentStack("fzbe:vss_asval_grip"));
                output.accept(attachmentStack("fzbe:vss_tactical_grip"));
                output.accept(attachmentStack("fzbe:pp2000_stock"));
                output.accept(attachmentStack("fzbe:pp2000_mag_stock_1"));
                output.accept(attachmentStack("fzbe:pp2000_mag_stock_2"));
                output.accept(attachmentStack("fzbe:pp2000_flashlight"));

                // ===== Обвесы: магазины =====
                output.accept(attachmentStack("fzbe:aks74u_extended_mag_1"));
                output.accept(attachmentStack("fzbe:aks74u_extended_mag_2"));
                output.accept(attachmentStack("fzbe:aks74u_extended_mag_3"));
                output.accept(attachmentStack("fzbe:izh18_extended_mag_1"));
                output.accept(attachmentStack("fzbe:mc153_extended_mag_1"));
                output.accept(attachmentStack("fzbe:mc153_extended_mag_2"));
                output.accept(attachmentStack("fzbe:gsh18_extended_mag_1"));
                output.accept(attachmentStack("fzbe:kord_extended_mag_1"));
                output.accept(attachmentStack("fzbe:kord_extended_mag_2"));
                output.accept(attachmentStack("fzbe:gauss_extended_mag_1"));
                output.accept(attachmentStack("fzbe:vss_extended_mag_1"));
                output.accept(attachmentStack("fzbe:vss_extended_mag_2"));
                output.accept(attachmentStack("fzbe:saiga12k_extended_mag_1"));
                output.accept(attachmentStack("fzbe:saiga12k_extended_mag_2"));
                output.accept(attachmentStack("fzbe:saiga12k_extended_mag_3"));
                output.accept(attachmentStack("fzbe:saiga12k_extension_tube"));
                output.accept(attachmentStack("fzbe:kiparis_extended_mag_1"));
                output.accept(attachmentStack("fzbe:kiparis_extended_mag_2"));
                output.accept(attachmentStack("fzbe:pp2000_extended_mag_1"));

                // ===== Обвесы: прочее =====
                output.accept(attachmentStack("fzbe:blue_tape"));
            })
            .build());

    private static ItemStack gunStack(String gunId, int fullAmmo, String fireMode) {
        Item gunItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("tacz", "modern_kinetic_gun"));
        if (gunItem == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(gunItem);
        var tag = stack.getOrCreateTag();
        tag.putString("GunId", gunId);
        tag.putString("GunFireMode", fireMode);
        tag.putInt("GunCurrentAmmoCount", fullAmmo);
        tag.putBoolean("HasBulletInBarrel", true);
        return stack;
    }

    private static ItemStack ammoStack(String ammoId) {
        Item ammoItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("tacz", "ammo"));
        if (ammoItem == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(ammoItem);
        stack.getOrCreateTag().putString("AmmoId", ammoId);
        return stack;
    }

    private static ItemStack attachmentStack(String attachmentId) {
        Item attItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("tacz", "attachment"));
        if (attItem == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(attItem);
        stack.getOrCreateTag().putString("AttachmentId", attachmentId);
        return stack;
    }

    private static ItemStack meleeStack(String meleeId) {
        Item meleeItem = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("lrtactical", "melee"));
        if (meleeItem == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(meleeItem);
        stack.getOrCreateTag().putString("MeleeWeaponId", meleeId);
        return stack;
    }

    private static ItemStack taczWorkbenchStack(String blockId) {
        Item item = ForgeRegistries.ITEMS.getValue(
            new ResourceLocation("tacz", "workbench_b"));
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putString("BlockId", blockId);
        return stack;
    }

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}