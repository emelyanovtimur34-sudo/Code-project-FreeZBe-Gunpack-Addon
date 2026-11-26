package com.fzbe.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class GunObtainedTrigger extends SimpleCriterionTrigger<GunObtainedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation("fzbe", "gun_obtained");

    @Override
    public ResourceLocation getId() { return ID; }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        String gunId = json.has("gun_id") ? json.get("gun_id").getAsString() : null;
        return new TriggerInstance(predicate, gunId);
    }

    public void trigger(ServerPlayer player, String gunId) {
        this.trigger(player, instance -> instance.matches(gunId));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final String requiredGunId;

        public TriggerInstance(ContextAwarePredicate player, String requiredGunId) {
            super(ID, player);
            this.requiredGunId = requiredGunId;
        }

        public boolean matches(String gunId) {
            if (this.requiredGunId == null) return true;
            return this.requiredGunId.equals(gunId);
        }
    }
}