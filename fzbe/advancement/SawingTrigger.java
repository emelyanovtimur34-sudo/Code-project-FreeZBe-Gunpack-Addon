package com.fzbe.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class SawingTrigger extends SimpleCriterionTrigger<SawingTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation("fzbe", "sawing");

    @Override
    public ResourceLocation getId() { return ID; }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        // Читаем параметр is_gun из JSON достижения
        Boolean isGunRequired = null;
        if (json.has("is_gun")) {
            isGunRequired = json.get("is_gun").getAsBoolean();
        }
        return new TriggerInstance(predicate, isGunRequired);
    }

    public void trigger(ServerPlayer player, boolean isGun) {
        // Вызываем проверку, передавая реальный тип предмета (оружие или обвес)
        this.trigger(player, instance -> instance.matches(isGun));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final Boolean isGunRequired;

        public TriggerInstance(ContextAwarePredicate player, Boolean isGunRequired) { 
            super(ID, player); 
            this.isGunRequired = isGunRequired;
        }

        public boolean matches(boolean isGun) {
            // Если в JSON не указан is_gun, достижение срабатывает на всё
            if (this.isGunRequired == null) return true;
            // Иначе проверяем совпадение
            return this.isGunRequired == isGun;
        }
    }
}