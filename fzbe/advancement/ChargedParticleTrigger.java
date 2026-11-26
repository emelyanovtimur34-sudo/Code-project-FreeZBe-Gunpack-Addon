package com.fzbe.advancement;

import com.fzbe.registry.ModItems;
import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class ChargedParticleTrigger extends SimpleCriterionTrigger<ChargedParticleTrigger.TriggerInstance> {

    public static final ResourceLocation ID = new ResourceLocation("fzbe", "charged_particle_pickup");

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
            return !stack.isEmpty()
                && stack.is(ModItems.CHARGED_PARTICLE.get())
                && stack.hasTag()
                && stack.getTag().getBoolean("ChargedCreeperDrop");
        }
    }
}