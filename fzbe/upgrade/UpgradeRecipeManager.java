package com.fzbe.upgrade;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UpgradeRecipeManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();
    public static final Map<String, List<UpgradeRecipe>> RECIPES = new HashMap<>();

    public UpgradeRecipeManager() {
        super(GSON, "upgrades");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objectMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        RECIPES.clear();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objectMap.entrySet()) {
            try {
                JsonObject json = entry.getValue().getAsJsonObject();
                String baseGun = json.get("base_gun").getAsString();
                List<UpgradeRecipe> list = new ArrayList<>();

                json.getAsJsonArray("upgrades").forEach(upgElement -> {
                    JsonObject upg = upgElement.getAsJsonObject();
                    List<UpgradeRecipe.ResourceReq> resList = new ArrayList<>();

                    if (upg.has("resources")) {
                        upg.getAsJsonArray("resources").forEach(res -> {
                            JsonObject r = res.getAsJsonObject();
                            resList.add(new UpgradeRecipe.ResourceReq(r.get("item").getAsString(), r.get("count").getAsInt()));
                        });
                    }

                    List<String> prevList = new ArrayList<>();
                    if (upg.has("required_previous")) {
                        upg.getAsJsonArray("required_previous").forEach(p -> prevList.add(p.getAsString()));
                    }

                    List<String> blockList = new ArrayList<>();
                    if (upg.has("blocked_by")) {
                        upg.getAsJsonArray("blocked_by").forEach(p -> blockList.add(p.getAsString()));
                    }

                    CompoundTag customNbt = new CompoundTag();
                    if (upg.has("nbt")) {
                        Tag converted = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, upg.get("nbt"));
                        if (converted instanceof CompoundTag compound) customNbt = compound;
                    }

                    ItemStack iconStack = parseIcon(upg.get("icon"));
                    ResourceLocation iconTex = upg.has("icon_texture") ? new ResourceLocation(upg.get("icon_texture").getAsString()) : null;
                    ResourceLocation previewBefore = upg.has("preview_before") ? new ResourceLocation(upg.get("preview_before").getAsString()) : null;
                    ResourceLocation previewAfter = upg.has("preview_after") ? new ResourceLocation(upg.get("preview_after").getAsString()) : null;
                    
                    boolean alreadyApplied = upg.has("already_applied") && upg.get("already_applied").getAsBoolean();

                    list.add(new UpgradeRecipe(
                        upg.get("upgrade_id").getAsString(),
                        upg.get("name").getAsString(),
                        upg.has("short_name") ? upg.get("short_name").getAsString() : upg.get("name").getAsString(),
                        upg.get("result_gun").getAsString(),
                        upg.get("tool_level").getAsInt(),
                        upg.has("xp_cost") ? upg.get("xp_cost").getAsInt() : 0,
                        iconStack,
                        iconTex,
                        resList,
                        prevList,
                        blockList,
                        customNbt,
                        previewBefore,
                        previewAfter,
                        alreadyApplied
                    ));
                });
                RECIPES.put(baseGun, list);
            } catch (Exception e) {
                System.err.println("[FZBE] Failed to load upgrade file " + entry.getKey() + ": " + e.getMessage());
            }
        }
    }

    private ItemStack parseIcon(JsonElement json) {
        if (json == null) return new ItemStack(Items.BARRIER);
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(json.getAsString()));
            return item != null ? new ItemStack(item) : new ItemStack(Items.BARRIER);
        }
        if (json.isJsonObject()) {
            JsonObject obj = json.getAsJsonObject();
            String itemId = obj.has("item") ? obj.get("item").getAsString() : "minecraft:barrier";
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
            ItemStack stack = item != null ? new ItemStack(item) : new ItemStack(Items.BARRIER);
            if (obj.has("nbt")) {
                Tag converted = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, obj.get("nbt"));
                if (converted instanceof CompoundTag compound) stack.setTag(compound);
            }
            return stack;
        }
        return new ItemStack(Items.BARRIER);
    }
}