package com.fzbe.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class AmmoNamespaceCycler {

    /** Порог схожести для «того же» патрона (0..1). */
    private static final double SIMILARITY_THRESHOLD = 0.75;

    /**
     * Нормализует путь: нижний регистр, только буквы и цифры.
     * Пример: "545x39" -> "54539", "545_39" -> "54539", "5.45x39" -> "54539".
     */
    private static String normalize(String path) {
        if (path == null) return "";
        return path.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /**
     * Извлекает «калибр» — первую группу цифр в нормализованной строке.
     * Пример: "54539" -> "545", "76239" -> "762", "12gauge" -> "12".
     */
    private static String extractCaliber(String normalized) {
        int i = 0;
        while (i < normalized.length() && Character.isDigit(normalized.charAt(i))) i++;
        return normalized.substring(0, i);
    }

    /**
     * Схожесть двух строк через коэффициент Жаккара по биграммам.
     * Возвращает 0..1. Устойчив к перестановкам и небольшим различиям.
     */
    private static double similarity(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) return 1.0;
        if (a.isEmpty() || b.isEmpty()) return 0.0;

        Set<String> bigramsA = bigrams(a);
        Set<String> bigramsB = bigrams(b);

        Set<String> intersection = new HashSet<>(bigramsA);
        intersection.retainAll(bigramsB);

        Set<String> union = new HashSet<>(bigramsA);
        union.addAll(bigramsB);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    private static Set<String> bigrams(String s) {
        Set<String> result = new HashSet<>();
        if (s.length() == 1) {
            result.add(s);
        } else {
            for (int i = 0; i < s.length() - 1; i++) {
                result.add(s.substring(i, i + 2));
            }
        }
        return result;
    }

    /**
     * Возвращает true, если два пути обозначают «тот же» патрон с точки зрения fuzzy-сравнения.
     */
    public static boolean isSameAmmoPath(String pathA, String pathB) {
        String na = normalize(pathA);
        String nb = normalize(pathB);
        if (na.equals(nb)) return true; // точное совпадение после нормализации

        // Защита от ложных срабатываний: калибр (первая группа цифр) должен совпадать
        String ca = extractCaliber(na);
        String cb = extractCaliber(nb);
        if (!ca.isEmpty() && !cb.isEmpty() && !ca.equals(cb)) {
            return false;
        }

        return similarity(na, nb) >= SIMILARITY_THRESHOLD;
    }

    /**
     * Ищет все варианты патрона (включая сам исходный) по fuzzy-сравнению пути.
     */
    public static List<ResourceLocation> findVariants(ResourceLocation currentAmmoId) {
        if (currentAmmoId == null) return Collections.emptyList();
        String basePath = currentAmmoId.getPath();

        List<ResourceLocation> variants = new ArrayList<>();
        var ammoEntries = TimelessAPI.getAllCommonAmmoIndex();
        if (ammoEntries != null) {
            for (var entry : ammoEntries) {
                ResourceLocation id = entry.getKey();
                if (isSameAmmoPath(id.getPath(), basePath)) {
                    variants.add(id);
                }
            }
        }

        // Стабильная сортировка: сначала точное совпадение пути, потом по неймспейсу
        variants.sort(Comparator
                .comparing((ResourceLocation id) -> !id.getPath().equals(basePath))
                .thenComparing(ResourceLocation::getNamespace)
                .thenComparing(ResourceLocation::getPath));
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
