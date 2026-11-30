package com.fzbe.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "fzbe", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class KeyBindings {
    public static final String CATEGORY = "key.categories.fzbe";

    // Меню модификаций (K)
    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key.fzbe.open_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            CATEGORY
    );

    // Конвертер патронов (V)
    public static final KeyMapping CONVERT_AMMO = new KeyMapping(
            "key.fzbe.convert_ammo",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    // Меню сравнения характеристик (J)
    public static final KeyMapping COMPARE_MENU = new KeyMapping(
            "key.fzbe.compare_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            CATEGORY
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MENU);
        event.register(CONVERT_AMMO);
        event.register(COMPARE_MENU);
    }
}