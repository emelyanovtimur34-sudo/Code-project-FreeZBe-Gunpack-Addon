package com.fzbe.sawing;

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
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SawingRecipeManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();
    public static final List<SawingRecipe> RECIPES = new ArrayList<>();

    public SawingRecipeManager() {
        super(GSON, "sawing");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objectMap, ResourceManager resourceManager, ProfilerFiller profiler) {
        RECIPES.clear();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objectMap.entrySet()) {
            try {
                JsonObject json = entry.getValue().getAsJsonObject();
                
                JsonObject inputObj = json.getAsJsonObject("input");
                String inputGunId = null;
                
                if (inputObj.has("nbt")) {
                    JsonObject nbtObj = inputObj.getAsJsonObject("nbt");
                    if (nbtObj.has("GunId")) {
                        inputGunId = nbtObj.get("GunId").getAsString();
                    } else if (nbtObj.has("AttachmentId")) {
                        inputGunId = nbtObj.get("AttachmentId").getAsString();
                    }
                }
                
                if (inputGunId == null && inputObj.has("item")) {
                    inputGunId = inputObj.get("item").getAsString();
                }

                if (inputGunId == null) continue;

                // Парсим входной предмет целиком (с NBT)
                ItemStack inputStack = parseItemStack(inputObj);

                String toolItemId = json.getAsJsonObject("tool").get("item").getAsString();
                boolean isLeftSide = json.has("is_left_side") && json.get("is_left_side").getAsBoolean();
                String actionKey = json.has("action_key") ? json.get("action_key").getAsString() : "jei.fzbe.sawing.stock";

                ItemStack output = parseItemStack(json.getAsJsonObject("output"));
                ItemStack waste = json.has("waste") ? parseItemStack(json.getAsJsonObject("waste")) : ItemStack.EMPTY;
                
                List<String> blockedAttachments = new ArrayList<>();
                if (json.has("blocked_attachments")) {
                    json.getAsJsonArray("blocked_attachments").forEach(e -> blockedAttachments.add(e.getAsString()));
                }

                int toolDamage = json.has("tool_damage") ? json.get("tool_damage").getAsInt() : 1;
                
                ResourceLocation previewIn = json.has("preview_input") ? new ResourceLocation(json.get("preview_input").getAsString()) : null;
                ResourceLocation previewOut = json.has("preview_output") ? new ResourceLocation(json.get("preview_output").getAsString()) : null;
                ResourceLocation overlay = json.has("overlay") ? new ResourceLocation(json.get("overlay").getAsString()) : null;

                // Сохраняем рецепт вместе с готовым inputStack
                RECIPES.add(new SawingRecipe(inputGunId, inputStack, toolItemId, isLeftSide, output, waste, blockedAttachments, toolDamage, actionKey, previewIn, previewOut, overlay));
            } catch (Exception e) {
                System.err.println("[FZBE] Failed to load sawing recipe " + entry.getKey() + ": " + e.getMessage());
            }
        }
    }

    private ItemStack parseItemStack(JsonObject obj) {
        if (obj == null) return ItemStack.EMPTY;
        String itemId = obj.has("item") ? obj.get("item").getAsString() : "minecraft:air";
        int count = obj.has("count") ? obj.get("count").getAsInt() : 1;
        
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        ItemStack stack = item != null ? new ItemStack(item, count) : ItemStack.EMPTY;
        
        if (obj.has("nbt")) {
            Tag converted = JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, obj.get("nbt"));
            if (converted instanceof CompoundTag compound) {
                // Распаковываем вложенный tag (особенность формата TACZ/рецептов)
                if (compound.contains("tag")) {
                    stack.setTag(compound.getCompound("tag"));
                } else {
                    stack.setTag(compound);
                }
            }
        }
        return stack;
    }
}