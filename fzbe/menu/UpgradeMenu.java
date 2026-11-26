package com.fzbe.menu;

import com.fzbe.FzbeMod; // <--- ИМПОРТ
import com.fzbe.item.ModTools;
import com.fzbe.network.PacketHandler;
import com.fzbe.network.PacketSyncUpgrades;
import com.fzbe.registry.ModBlocks;
import com.fzbe.registry.ModMenus;
import com.fzbe.upgrade.UpgradeRecipe;
import com.fzbe.upgrade.UpgradeRecipeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class UpgradeMenu extends AbstractContainerMenu {

    private final Container inputSlots = new SimpleContainer(2);
    private final Level level;
    private final BlockPos pos;
    private final Player player;

    private List<PacketSyncUpgrades.UpgradeInfo> clientUpgrades = new ArrayList<>();
    private String lastGunId = null;

    public UpgradeMenu(int id, Inventory inv, Player player, Level level, BlockPos pos) {
        super(ModMenus.UPGRADE_MENU.get(), id);
        this.player = player;
        this.level = level;
        this.pos = pos;

        this.addSlot(new Slot(inputSlots, 0, 184, 120) {
            @Override public boolean mayPlace(ItemStack stack) { return SawingMenu.getGunId(stack) != null; }
        });

        this.addSlot(new Slot(inputSlots, 1, 184, 151) {
            @Override public boolean mayPlace(ItemStack stack) { return getToolLevel(stack) > 0; }
        });

        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 106 + row * 18));
                
        for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 164));
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();

        if (!this.level.isClientSide && this.player instanceof ServerPlayer serverPlayer) {
            String currentGunId = SawingMenu.getGunId(this.inputSlots.getItem(0));
            if (!Objects.equals(currentGunId, lastGunId)) {
                lastGunId = currentGunId;
                sendUpgradesToClient(serverPlayer);
            }
        }
    }

    private void sendUpgradesToClient(ServerPlayer player) {
        List<PacketSyncUpgrades.UpgradeInfo> infos = new ArrayList<>();
        String gunId = SawingMenu.getGunId(this.inputSlots.getItem(0));

        if (gunId != null) {
            List<UpgradeRecipe> recipes = UpgradeRecipeManager.RECIPES.getOrDefault(gunId, new ArrayList<>());
            for (UpgradeRecipe r : recipes) {
                List<PacketSyncUpgrades.ResourceRequirement> resources = new ArrayList<>();
                for (UpgradeRecipe.ResourceReq req : r.resources) {
                    var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(req.itemId));
                    ItemStack icon = item != null ? new ItemStack(item) : ItemStack.EMPTY;
                    resources.add(new PacketSyncUpgrades.ResourceRequirement(icon, req.count));
                }
                infos.add(new PacketSyncUpgrades.UpgradeInfo(
                    r.upgradeId, r.nameKey, r.shortNameKey, r.resultGun,
                    r.icon, r.iconTexture, r.xpCost, r.toolLevel, resources, r.requiredPrevious, r.blockedBy,
                    r.previewBefore, r.previewAfter, r.alreadyApplied // <--- Передаем флаг
                ));
            }
        }

        PacketHandler.INSTANCE.send(
            PacketDistributor.PLAYER.with(() -> player),
            new PacketSyncUpgrades(infos)
        );
    }

    public List<PacketSyncUpgrades.UpgradeInfo> getClientUpgrades() { return clientUpgrades; }
    public void setClientUpgrades(List<PacketSyncUpgrades.UpgradeInfo> upgrades) { this.clientUpgrades = upgrades; }

    public boolean tryApplyUpgrade(ServerPlayer player, String upgradeId) {
        if (!stillValid(player)) return false;
        ItemStack gun = inputSlots.getItem(0);
        ItemStack tool = inputSlots.getItem(1);
        String gunId = SawingMenu.getGunId(gun);
        if (gunId == null) return false;
        UpgradeRecipe recipe = UpgradeRecipeManager.RECIPES.getOrDefault(gunId, new ArrayList<>()).stream()
                .filter(r -> r.upgradeId.equals(upgradeId)).findFirst().orElse(null);
        if (recipe == null) return false;
        if (getToolLevel(tool) < recipe.toolLevel) return false;
        List<String> applied = getAppliedUpgrades(gun);
        if (applied.contains(recipe.upgradeId)) return false;
        for (String req : recipe.requiredPrevious) if (!applied.contains(req)) return false;
        if (player.experienceLevel < recipe.xpCost) return false;
        if (!hasResources(player, recipe.resources)) return false;

        consumeResources(player, recipe.resources);
        player.giveExperienceLevels(-recipe.xpCost);
        CompoundTag tag = gun.getOrCreateTag();
        tag.putString("GunId", recipe.resultGun);
        if (recipe.customNbt != null && !recipe.customNbt.isEmpty()) tag.merge(recipe.customNbt);
        ListTag listTag = tag.getList("AppliedUpgrades", 8);
        listTag.add(StringTag.valueOf(recipe.upgradeId));
        tag.put("AppliedUpgrades", listTag);

        // === ВЫЗОВ ТРИГГЕРА ДОСТИЖЕНИЙ ===
        FzbeMod.UPGRADE_APPLIED.trigger(player, recipe.upgradeId);

        player.displayClientMessage(Component.translatable("gui.fzbe.upgrade.success"), true);
        this.broadcastChanges();
        return true;
    }

    public static int getToolLevel(ItemStack tool) {
        if (tool.isEmpty()) return 0;
        if (tool.is(ModTools.TOOL_BASIC.get())) return 1;
        if (tool.is(ModTools.TOOL_ADVANCED.get())) return 2;
        if (tool.is(ModTools.TOOL_PRO.get())) return 3;
        return 0;
    }

    public static List<String> getAppliedUpgrades(ItemStack gun) {
        List<String> applied = new ArrayList<>();
        if (gun.hasTag() && gun.getTag().contains("AppliedUpgrades")) {
            gun.getTag().getList("AppliedUpgrades", 8).forEach(t -> applied.add(t.getAsString()));
        }
        return applied;
    }

    private boolean hasResources(Player player, List<UpgradeRecipe.ResourceReq> resources) {
        for (UpgradeRecipe.ResourceReq req : resources) {
            int count = req.count;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (key != null && key.toString().equals(req.itemId)) count -= stack.getCount();
            }
            if (count > 0) return false;
        }
        return true;
    }

    private void consumeResources(Player player, List<UpgradeRecipe.ResourceReq> resources) {
        for (UpgradeRecipe.ResourceReq req : resources) {
            int count = req.count;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (key != null && key.toString().equals(req.itemId)) {
                    int toTake = Math.min(count, stack.getCount());
                    stack.shrink(toTake);
                    count -= toTake;
                    if (count <= 0) break;
                }
            }
        }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D
            && level.getBlockState(pos).getBlock() == ModBlocks.UPGRADE_TABLE.get();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.inputSlots);
    }

    public BlockPos getPos() { return pos; }
    public Container getInputSlots() { return inputSlots; }
}