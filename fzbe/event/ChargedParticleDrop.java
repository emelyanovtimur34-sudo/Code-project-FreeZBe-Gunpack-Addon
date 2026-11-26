package com.fzbe.event;

import com.fzbe.FzbeMod;
import com.fzbe.registry.ModItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = FzbeMod.MOD_ID)
public class ChargedParticleDrop {

    private static final Random RANDOM = new Random();
    private static final float DROP_CHANCE = 0.3f;

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Creeper creeper)) return;
        if (!creeper.isPowered()) return;
        if (RANDOM.nextFloat() >= DROP_CHANCE) return;

        // Создаём предмет
        ItemStack stack = new ItemStack(ModItems.CHARGED_PARTICLE.get());
        
        // ДОБАВЛЯЕМ МАРКЕР для достижения
        stack.getOrCreateTag().putBoolean("ChargedCreeperDrop", true);

        ItemEntity itemEntity = new ItemEntity(
            creeper.level(),
            creeper.getX(),
            creeper.getY(),
            creeper.getZ(),
            stack
        );
        event.getDrops().add(itemEntity);
    }
}