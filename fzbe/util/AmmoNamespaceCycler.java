package com.fzbe.util;

import com.tacz.guns.api.TimelessAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.tacz.guns.api.item.IAmmo;

import java.util.*;

public final class AmmoNamespaceCycler {

    public static List<ResourceLocation> findVariants(ResourceLocation currentAmmoId) {
        if (currentAmmoId == null) return Collections.emptyList();
        String basePath = currentAmmoId.getPath();
        
        List<ResourceLocation> variants = new ArrayList<>();
        
        // В вашей версии TACZ getAllCommonAmmoIndex() возвращает Set<Entry<...>>
        // Поэтому итерируемся напрямую, без .entrySet()
        var ammoEntries = TimelessAPI.getAllCommonAmmoIndex();
        if (ammoEntries != null) {
            for (var entry : ammoEntries) {
                ResourceLocation id = entry.getKey();
                if (id.getPath().equals(basePath)) {
                    variants.add(id);
                }
            }
        }
        
        variants.sort(Comparator.comparing(ResourceLocation::getNamespace));
        return variants;
    }

    public static ResourceLocation getNextVariant(ResourceLocation currentAmmoId) {
        List<ResourceLocation> variants = findVariants(currentAmmoId);
        if (variants.size() <= 1) return null;
        
        int currentIndex = variants.indexOf(currentAmmoId);
        if (currentIndex == -1) return variants.get(0);
        
        int nextIndex = (currentIndex + 1) % variants.size();
        return variants.get(nextIndex);
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.getItem() instanceof IAmmo;
    }

    public static ResourceLocation getAmmoId(ItemStack stack) {
        if (stack.getItem() instanceof IAmmo ammo) {
            return ammo.getAmmoId(stack);
        }
        return null;
    }
}