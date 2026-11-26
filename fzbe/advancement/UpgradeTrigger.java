package com.fzbe.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class UpgradeTrigger extends SimpleCriterionTrigger<UpgradeTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation("fzbe", "upgrade_applied");

    @Override
    public ResourceLocation getId() { return ID; }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        // Читаем ID улучшения из JSON (если указано)
        String requiredId = json.has("upgrade_id") ? json.get("upgrade_id").getAsString() : null;
        return new TriggerInstance(predicate, requiredId);
    }

    public void trigger(ServerPlayer player, String upgradeId) {
        this.trigger(player, instance -> instance.matches(upgradeId));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final String requiredUpgradeId;

        public TriggerInstance(ContextAwarePredicate player, String requiredUpgradeId) {
            super(ID, player);
            this.requiredUpgradeId = requiredUpgradeId;
        }

        public boolean matches(String upgradeId) {
            // Если конкретное улучшение не требуется, засчитываем любое
            if (this.requiredUpgradeId == null) return true;
            // Иначе проверяем совпадение
            return this.requiredUpgradeId.equals(upgradeId);
        }
    }
}