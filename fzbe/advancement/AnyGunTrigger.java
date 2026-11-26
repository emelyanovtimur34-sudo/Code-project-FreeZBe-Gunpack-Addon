package com.fzbe.advancement;

import com.google.gson.JsonObject;
import com.tacz.guns.api.item.IGun;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class AnyGunTrigger extends SimpleCriterionTrigger<AnyGunTrigger.TriggerInstance> {
    public static final ResourceLocation ID = new ResourceLocation("fzbe", "any_gun_obtained");

    @Override
    public ResourceLocation getId() { return ID; }

    @Override
    protected TriggerInstance createInstance(JsonObject json, ContextAwarePredicate predicate, DeserializationContext context) {
        return new TriggerInstance(predicate);
    }

    public void trigger(ServerPlayer player, ItemStack stack) {
        this.trigger(player, instance -> instance.matches(stack));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        public TriggerInstance(ContextAwarePredicate player) { super(ID, player); }

        public boolean matches(ItemStack stack) {
            if (stack.isEmpty() || !stack.hasTag()) return false;
            if (!(stack.getItem() instanceof IGun)) return false;
            String gunId = stack.getTag().getString("GunId");
            return gunId.startsWith("fzbe:");
        }
    }
}