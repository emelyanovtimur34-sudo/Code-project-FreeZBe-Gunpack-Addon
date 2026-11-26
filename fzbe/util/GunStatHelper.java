package com.fzbe.util;

import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.modifier.ParameterizedCachePair;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.attachment.Modifier;
import com.tacz.guns.resource.pojo.data.gun.ExtraDamage;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunRecoilKeyFrame;
import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GunStatHelper {

    /** Границы процентов улучшений (единые для клиента и сервера) */
    public static final int MIN_PERCENT = -1000;
    public static final int MAX_PERCENT = 1000;

    public enum ApplyMode { MORE_IS_BETTER_SCALE, LESS_IS_BETTER_SCALE }

    public record StatDef(String key, String translationKey, ApplyMode mode) {
        public String nbtKey() { return "FzbeUpgrade" + key; }
    }

    public static final Map<String, StatDef> STATS = new LinkedHashMap<>();

    static {
        register("Rpm",        "gui.tacz.gun_refit.property_diagrams.rpm",                ApplyMode.MORE_IS_BETTER_SCALE);
        register("Damage",     "gui.tacz.gun_refit.property_diagrams.damage",             ApplyMode.MORE_IS_BETTER_SCALE);
        register("Speed",      "gui.tacz.gun_refit.property_diagrams.ammo_speed",         ApplyMode.MORE_IS_BETTER_SCALE);
        register("Recoil",     "gui.tacz.gun_refit.property_diagrams.pitch",              ApplyMode.LESS_IS_BETTER_SCALE);
        register("Inaccuracy", "gui.tacz.gun_refit.property_diagrams.hipfire_inaccuracy", ApplyMode.LESS_IS_BETTER_SCALE);
        register("Weight",     "gui.tacz.gun_refit.property_diagrams.weight",             ApplyMode.LESS_IS_BETTER_SCALE);
        register("Armor",      "gui.tacz.gun_refit.property_diagrams.armor_ignore",       ApplyMode.MORE_IS_BETTER_SCALE);
        register("Pierce",     "gui.tacz.gun_refit.property_diagrams.pierce",             ApplyMode.MORE_IS_BETTER_SCALE);
        register("Ads",        "gui.tacz.gun_refit.property_diagrams.ads",                ApplyMode.LESS_IS_BETTER_SCALE);
        register("Headshot",   "gui.tacz.gun_refit.property_diagrams.head_shot",          ApplyMode.MORE_IS_BETTER_SCALE);
        register("Knockback",  "gui.tacz.gun_refit.property_diagrams.knockback",          ApplyMode.MORE_IS_BETTER_SCALE);
    }

    private static void register(String key, String translationKey, ApplyMode mode) {
        STATS.put(key, new StatDef(key, translationKey, mode));
    }

    public static boolean isValidStat(String key) {
        return key != null && STATS.containsKey(capitalize(key));
    }

    public static int clampPercent(int value) {
        return Mth.clamp(value, MIN_PERCENT, MAX_PERCENT);
    }

    public static double scale(String statKey, double value, int percent) {
        StatDef def = STATS.get(capitalize(statKey));
        if (def == null || percent == 0) return value;
        double factor = def.mode() == ApplyMode.MORE_IS_BETTER_SCALE
                ? 1.0 + percent / 100.0
                : Math.max(0.0, 1.0 - percent / 100.0);
        return value * factor;
    }

    // ---------- NBT ----------

    public static void setStatUpgrade(ItemStack gun, String statName, int percent) {
        if (gun.isEmpty() || !isValidStat(statName)) return;
        int clamped = clampPercent(percent);
        CompoundTag tag = gun.getOrCreateTag();
        if (clamped == 0) tag.remove("FzbeUpgrade" + capitalize(statName));
        else tag.putInt("FzbeUpgrade" + capitalize(statName), clamped);
    }

    public static int getStatUpgrade(ItemStack gun, String statName) {
        if (gun.isEmpty() || !gun.hasTag() || !isValidStat(statName)) return 0;
        return gun.getTag().getInt("FzbeUpgrade" + capitalize(statName));
    }

    public static void clearAllUpgrades(ItemStack gun) {
        if (gun.isEmpty() || !gun.hasTag()) return;
        CompoundTag tag = gun.getTag();
        for (StatDef def : STATS.values()) tag.remove(def.nbtKey());
    }

    public static boolean hasAnyUpgrade(ItemStack gun) {
        if (gun.isEmpty() || !gun.hasTag()) return false;
        for (StatDef def : STATS.values()) {
            if (gun.getTag().getInt(def.nbtKey()) != 0) return true;
        }
        return false;
    }

    public static int totalUpgradePercent(ItemStack gun) {
        int total = 0;
        for (StatDef def : STATS.values()) total += Math.abs(getStatUpgrade(gun, def.key()));
        return total;
    }

    private static String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase(Locale.ROOT) + str.substring(1);
    }

    // ---------- Применение к кэшу TACZ ----------

    public static void applyUpgradesToCache(ItemStack gun, AttachmentCacheProperty cache) {
        if (gun.isEmpty() || !gun.hasTag()) return;
        CompoundTag tag = gun.getTag();

        int rpmPercent = tag.getInt("FzbeUpgradeRpm");
        if (rpmPercent != 0) {
            Integer current = cache.getCache(GunProperties.ROUNDS_PER_MINUTE);
            if (current != null && current > 0) {
                cache.setCache(GunProperties.ROUNDS_PER_MINUTE, (int) Math.round(scale("Rpm", current, rpmPercent)));
            }
        }

        int dmgPercent = tag.getInt("FzbeUpgradeDamage");
        if (dmgPercent != 0) {
            LinkedList<ExtraDamage.DistanceDamagePair> current = cache.getCache(GunProperties.DAMAGE);
            if (current != null && !current.isEmpty()) {
                LinkedList<ExtraDamage.DistanceDamagePair> newList = new LinkedList<>();
                for (ExtraDamage.DistanceDamagePair pair : current) {
                    newList.add(new ExtraDamage.DistanceDamagePair(pair.getDistance(),
                            (float) scale("Damage", pair.getDamage(), dmgPercent)));
                }
                cache.setCache(GunProperties.DAMAGE, newList);
            }
        }

        int speedPercent = tag.getInt("FzbeUpgradeSpeed");
        if (speedPercent != 0) {
            Float current = cache.getCache(GunProperties.AMMO_SPEED);
            if (current != null && current > 0) {
                cache.setCache(GunProperties.AMMO_SPEED, (float) scale("Speed", current, speedPercent));
            }
        }

        int recoilPercent = tag.getInt("FzbeUpgradeRecoil");
        if (recoilPercent != 0) {
            ParameterizedCachePair<Float, Float> current = cache.getCache(GunProperties.RECOIL);
            if (current != null) {
                Float basePitch = current.left().getDefaultValue();
                Float baseYaw = current.right().getDefaultValue();
                float newPitch = (float) scale("Recoil", current.left().eval(basePitch), recoilPercent);
                float newYaw = (float) scale("Recoil", current.right().eval(baseYaw), recoilPercent);

                Modifier pitchMod = new Modifier();
                if (basePitch != 0) pitchMod.setPercent((newPitch / basePitch) - 1.0);
                else pitchMod.setAddend(newPitch);

                Modifier yawMod = new Modifier();
                if (baseYaw != 0) yawMod.setPercent((newYaw / baseYaw) - 1.0);
                else yawMod.setAddend(newYaw);

                cache.setCache(GunProperties.RECOIL, ParameterizedCachePair.of(
                        List.of(pitchMod), List.of(yawMod), basePitch, baseYaw));
            }
        }

        int inaccPercent = tag.getInt("FzbeUpgradeInaccuracy");
        if (inaccPercent != 0) {
            Map<InaccuracyType, Float> current = cache.getCache(GunProperties.INACCURACY);
            if (current != null && !current.isEmpty()) {
                Map<InaccuracyType, Float> newMap = new HashMap<>();
                for (Map.Entry<InaccuracyType, Float> e : current.entrySet()) {
                    newMap.put(e.getKey(), (float) scale("Inaccuracy", e.getValue(), inaccPercent));
                }
                cache.setCache(GunProperties.INACCURACY, newMap);
            }
        }

        int weightPercent = tag.getInt("FzbeUpgradeWeight");
        if (weightPercent != 0) {
            Float current = cache.getCache(GunProperties.WEIGHT);
            if (current != null) cache.setCache(GunProperties.WEIGHT, (float) scale("Weight", current, weightPercent));
        }

        int armorPercent = tag.getInt("FzbeUpgradeArmor");
        if (armorPercent != 0) {
            Float current = cache.getCache(GunProperties.ARMOR_IGNORE);
            if (current != null) cache.setCache(GunProperties.ARMOR_IGNORE, (float) scale("Armor", current, armorPercent));
        }

        int piercePercent = tag.getInt("FzbeUpgradePierce");
        if (piercePercent != 0) {
            Integer current = cache.getCache(GunProperties.PIERCE);
            if (current != null && current > 0) {
                cache.setCache(GunProperties.PIERCE, (int) Math.round(scale("Pierce", current, piercePercent)));
            }
        }

        int adsPercent = tag.getInt("FzbeUpgradeAds");
        if (adsPercent != 0) {
            Float current = cache.getCache(GunProperties.ADS_TIME);
            if (current != null && current > 0) {
                cache.setCache(GunProperties.ADS_TIME, (float) scale("Ads", current, adsPercent));
            }
        }

        int headshotPercent = tag.getInt("FzbeUpgradeHeadshot");
        if (headshotPercent != 0) {
            Float current = cache.getCache(GunProperties.HEADSHOT_MULTIPLIER);
            if (current != null) cache.setCache(GunProperties.HEADSHOT_MULTIPLIER, (float) scale("Headshot", current, headshotPercent));
        }

        int knockbackPercent = tag.getInt("FzbeUpgradeKnockback");
        if (knockbackPercent != 0) {
            Float current = cache.getCache(GunProperties.KNOCKBACK);
            if (current != null) cache.setCache(GunProperties.KNOCKBACK, (float) scale("Knockback", current, knockbackPercent));
        }
    }

    // ---------- Снапшоты "до/после" ----------

    public record StatSnapshot(StatDef def, int percent, double before, double after, String unit) {
        public boolean changed() { return percent != 0 && Math.abs(after - before) > 1e-6; }
    }

    public static List<StatSnapshot> computeSnapshots(ItemStack gun) {
        List<StatSnapshot> result = new ArrayList<>();
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) return result;
        CommonGunIndex index = TimelessAPI.getCommonGunIndex(iGun.getGunId(gun)).orElse(null);
        if (index == null) return result;

        GunData gunData = index.getGunData();
        FireMode fireMode = iGun.getFireMode(gun);

        double rpmBefore = fireMode == FireMode.BURST
                ? Math.max(gunData.getBurstData().getBpm(), 1)
                : gunData.getRoundsPerMinute(fireMode);
        double rpmAfter = fireMode == FireMode.BURST ? rpmBefore
                : Math.round(scale("Rpm", rpmBefore, getStatUpgrade(gun, "Rpm")));
        result.add(new StatSnapshot(STATS.get("Rpm"), getStatUpgrade(gun, "Rpm"), rpmBefore, rpmAfter, "rpm"));

        double dmgBefore = AttachmentDataUtils.getDamageWithAttachment(gun, gunData);
        result.add(new StatSnapshot(STATS.get("Damage"), getStatUpgrade(gun, "Damage"),
                dmgBefore, scale("Damage", dmgBefore, getStatUpgrade(gun, "Damage")), ""));

        double globalSpeed = AmmoConfig.GLOBAL_BULLET_SPEED_MODIFIER.get();
        double speedBefore = readBaseSpeed(gun, gunData, fireMode) * globalSpeed;
        result.add(new StatSnapshot(STATS.get("Speed"), getStatUpgrade(gun, "Speed"),
                speedBefore, scale("Speed", speedBefore, getStatUpgrade(gun, "Speed")), "m/s"));

        double[] recoil = readRecoilWithAttachments(gun, gunData);
        result.add(new StatSnapshot(STATS.get("Recoil"), getStatUpgrade(gun, "Recoil"),
                recoil[0], scale("Recoil", recoil[0], getStatUpgrade(gun, "Recoil")), ""));

        double inaccBefore = readInaccuracyWithAttachments(gun, gunData, fireMode, InaccuracyType.STAND);
        result.add(new StatSnapshot(STATS.get("Inaccuracy"), getStatUpgrade(gun, "Inaccuracy"),
                inaccBefore, scale("Inaccuracy", inaccBefore, getStatUpgrade(gun, "Inaccuracy")), ""));

        double weightBefore = AttachmentDataUtils.getWightWithAttachment(gun, gunData);
        result.add(new StatSnapshot(STATS.get("Weight"), getStatUpgrade(gun, "Weight"),
                weightBefore, scale("Weight", weightBefore, getStatUpgrade(gun, "Weight")), "kg"));

        double armorBefore = AttachmentDataUtils.getArmorIgnoreWithAttachment(gun, gunData);
        double armorAfter = scale("Armor", armorBefore, getStatUpgrade(gun, "Armor"));
        result.add(new StatSnapshot(STATS.get("Armor"), getStatUpgrade(gun, "Armor"),
                armorBefore * 100, armorAfter * 100, "%"));

        double pierceBefore = readSimpleModifierValue(gun, gunData, GunProperties.PIERCE.name(),
                gunData.getBulletData().getPierce());
        result.add(new StatSnapshot(STATS.get("Pierce"), getStatUpgrade(gun, "Pierce"),
                pierceBefore, Math.round(scale("Pierce", pierceBefore, getStatUpgrade(gun, "Pierce"))), ""));

        double adsBefore = readSimpleModifierValue(gun, gunData, GunProperties.ADS_TIME.name(), gunData.getAimTime());
        result.add(new StatSnapshot(STATS.get("Ads"), getStatUpgrade(gun, "Ads"),
                adsBefore, scale("Ads", adsBefore, getStatUpgrade(gun, "Ads")), "s"));

        double hsBefore = AttachmentDataUtils.getHeadshotMultiplier(gun, gunData);
        result.add(new StatSnapshot(STATS.get("Headshot"), getStatUpgrade(gun, "Headshot"),
                hsBefore, scale("Headshot", hsBefore, getStatUpgrade(gun, "Headshot")), "x"));

        double kbBefore = readSimpleModifierValue(gun, gunData, GunProperties.KNOCKBACK.name(),
                readBaseKnockback(gunData, fireMode));
        result.add(new StatSnapshot(STATS.get("Knockback"), getStatUpgrade(gun, "Knockback"),
                kbBefore, scale("Knockback", kbBefore, getStatUpgrade(gun, "Knockback")), ""));

        return result;
    }

    private static double readBaseSpeed(ItemStack gun, GunData gunData, FireMode fireMode) {
        float speed = gunData.getBulletData().getSpeed();
        var adjust = gunData.getFireModeAdjustData(fireMode);
        if (adjust != null) speed += adjust.getSpeed();
        return readSimpleModifierValue(gun, gunData, GunProperties.AMMO_SPEED.name(), speed);
    }

    private static double readBaseKnockback(GunData gunData, FireMode fireMode) {
        float base = gunData.getBulletData().getKnockback();
        var adjust = gunData.getFireModeAdjustData(fireMode);
        if (adjust != null) base += adjust.getKnockback();
        return base;
    }

    private static double readSimpleModifierValue(ItemStack gun, GunData gunData, String modifierId, double base) {
        List<Modifier> modifiers = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, data -> {
            var json = data.getModifier().get(modifierId);
            if (json != null && json.getValue() instanceof Modifier m) modifiers.add(m);
        });
        return AttachmentPropertyManager.eval(modifiers, base);
    }

    private static double[] readRecoilWithAttachments(ItemStack gun, GunData gunData) {
        var recoil = gunData.getRecoil();
        float basePitch = 0f, baseYaw = 0f;
        if (recoil != null) {
            basePitch = maxKeyFrame(recoil.getPitch());
            baseYaw = maxKeyFrame(recoil.getYaw());
        }
        List<Modifier> pitchMods = new ArrayList<>();
        List<Modifier> yawMods = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, data -> {
            var json = data.getModifier().get(GunProperties.RECOIL.name());
            if (json != null && json.getValue() instanceof it.unimi.dsi.fastutil.Pair<?, ?> pair) {
                if (pair.left() instanceof Modifier m) pitchMods.add(m);
                if (pair.right() instanceof Modifier m) yawMods.add(m);
            }
        });
        var cachePair = ParameterizedCachePair.of(pitchMods, yawMods, basePitch, baseYaw);
        return new double[]{ cachePair.left().eval(basePitch), cachePair.right().eval(baseYaw) };
    }

    private static float maxKeyFrame(GunRecoilKeyFrame[] frames) {
        if (frames == null || frames.length == 0) return 0;
        float[] value = frames[0].getValue();
        return Math.max(Math.abs(value[0]), Math.abs(value[1]));
    }

    private static double readInaccuracyWithAttachments(ItemStack gun, GunData gunData, FireMode fireMode, InaccuracyType type) {
        float addend = 0;
        var adjust = gunData.getFireModeAdjustData(fireMode);
        if (adjust != null) addend = type == InaccuracyType.AIM ? adjust.getAimInaccuracy() : adjust.getOtherInaccuracy();
        float base = gunData.getInaccuracy(type, addend);
        List<Modifier> modifiers = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, data -> {
            var json = data.getModifier().get(GunProperties.INACCURACY.name());
            if (json != null && json.getValue() instanceof Map<?, ?> map) {
                if (map.get(type) instanceof Modifier mod) modifiers.add(mod);
            }
        });
        return AttachmentPropertyManager.eval(modifiers, base);
    }

    // ---------- Тултип ----------

    public static List<Component> buildUpgradeTooltipLines(ItemStack gun) {
        List<Component> lines = new ArrayList<>();
        if (!hasAnyUpgrade(gun)) return lines;

        lines.add(Component.empty());
        lines.add(Component.translatable("tooltip.fzbe.upgrade.header")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));

        for (StatSnapshot s : computeSnapshots(gun)) {
            if (!s.changed()) continue;
            boolean positive = s.percent() > 0;
            ChatFormatting color = positive ? ChatFormatting.GREEN : ChatFormatting.RED;
            String sign = positive ? "+" : "";
            MutableComponent line = Component.literal(" ")
                    .append(Component.translatable(s.def().translationKey()))
                    .append(Component.literal(": "))
                    .append(Component.literal(formatValue(s.before(), s.unit())).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" → ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(formatValue(s.after(), s.unit())).withStyle(color))
                    .append(Component.literal(" (" + sign + s.percent() + "%)").withStyle(color));
            lines.add(line);
        }
        return lines;
    }

    private static String formatValue(double value, String unit) {
        String num = switch (unit) {
            case "rpm", "m/s" -> String.valueOf(Math.round(value));
            default -> (value == Math.rint(value))
                    ? String.valueOf((long) value)
                    : String.format(Locale.ROOT, "%.2f", value);
        };
        return switch (unit) {
            case "rpm" -> num + " rpm";
            case "m/s" -> num + " m/s";
            case "kg"  -> num + " kg";
            case "s"   -> num + " s";
            case "%"   -> num + "%";
            case "x"   -> "x" + num;
            default    -> num;
        };
    }
}