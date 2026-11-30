package com.fzbe.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;

/**
 * Извлечение характеристик в единицах Refit-меню TACZ.
 *
 * getBaseStats(gunId) — голый ствол из JSON;
 * getStats(stack)     — реальный стак с обвесами;
 * getStats(gunId, attachments) — сборка с заданным набором.
 */
public final class GunStatExtractor {

    private GunStatExtractor() {}

    public enum Unit { NONE, PERCENT, SECONDS, MS, MPS, METERS, KG, RPM, MULTIPLIER, BOOL }

    /** better: 1 — больше лучше, -1 — меньше лучше, 0 — не оценивается. */
    public record Stat(String cat, String key, float value, Unit unit, int better) {}

    public record TextStat(String cat, String key, String value) {}

    public record GunStats(
            ResourceLocation id,
            Map<String, Stat> stats,
            Map<String, TextStat> texts,
            boolean hasAttachments
    ) {
        public static final GunStats EMPTY = new GunStats(null, Map.of(), Map.of(), false);

        public float get(String key) {
            Stat s = stats.get(key);
            return s != null ? s.value() : 0f;
        }

        public String text(String key) {
            TextStat t = texts.get(key);
            return t != null ? t.value() : "";
        }

        public boolean isEmpty() { return id == null; }
    }

    public static GunStats getBaseStats(ResourceLocation gunId) {
        return build(gunId, null, new EnumMap<>(AttachmentType.class));
    }

    public static GunStats getStats(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return GunStats.EMPTY;
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) return GunStats.EMPTY;
        ResourceLocation gunId = iGun.getGunId(stack);
        EnumMap<AttachmentType, ResourceLocation> att = new EnumMap<>(AttachmentType.class);
        for (AttachmentType type : AttachmentType.values()) {
            if (type == AttachmentType.NONE) continue;
            ResourceLocation aid = iGun.getAttachmentId(stack, type);
            if (aid != null && !com.tacz.guns.api.DefaultAssets.isEmptyAttachmentId(aid)) {
                att.put(type, aid);
            }
        }
        return build(gunId, stack, att);
    }

    public static GunStats getStats(ResourceLocation gunId, Map<AttachmentType, ResourceLocation> attachments) {
        EnumMap<AttachmentType, ResourceLocation> att = new EnumMap<>(AttachmentType.class);
        if (attachments != null) att.putAll(attachments);
        return build(gunId, null, att);
    }

    private static GunStats build(ResourceLocation gunId, ItemStack realStack,
                                  EnumMap<AttachmentType, ResourceLocation> attachments) {
        if (gunId == null) return GunStats.EMPTY;
        var indexOpt = TimelessAPI.getCommonGunIndex(gunId);
        if (indexOpt.isEmpty()) return GunStats.EMPTY;

        CommonGunIndex index = indexOpt.get();
        GunData data = index.getGunData();
        if (data == null) return GunStats.EMPTY;

        ItemStack stack = realStack;
        boolean withAtt = !attachments.isEmpty();
        if (stack == null && withAtt) {
            GunItemBuilder builder = GunItemBuilder.create().setId(gunId);
            attachments.forEach(builder::putAttachment);
            stack = builder.build();
            if (stack.isEmpty()) stack = null;
        }

        FireMode mode = pickFireMode(data, stack);
        GunFireModeAdjustData adj = data.getFireModeAdjustData(mode);

        AttachmentCacheProperty cache = null;
        if (stack != null) {
            try {
                cache = new AttachmentCacheProperty();
                cache.eval(stack, data);
            } catch (Throwable t) {
                cache = null;
            }
        }

        double dmgMul = cfg(SyncConfig.DAMAGE_BASE_MULTIPLIER.get(), 1);
        double armorMul = cfg(SyncConfig.ARMOR_IGNORE_BASE_MULTIPLIER.get(), 1);
        double headMul = cfg(SyncConfig.HEAD_SHOT_BASE_MULTIPLIER.get(), 1);
        double speedMul = cfg(AmmoConfig.GLOBAL_BULLET_SPEED_MODIFIER.get(), 2);
        double weightSpeed = cfg(SyncConfig.WEIGHT_SPEED_MULTIPLIER.get(), 0.015);

        BulletData bullet = data.getBulletData();
        ExtraDamage extra = bullet != null ? bullet.getExtraDamage() : null;

        Map<String, Stat> s = new java.util.LinkedHashMap<>();
        Map<String, TextStat> t = new java.util.LinkedHashMap<>();

        // ---------- УРОН ----------
        float rawDamage = bullet != null ? bullet.getDamageAmount() : 0;
        float baseDamage = rawDamage;
        float effectiveRange = 0;
        if (extra != null) {
            LinkedList<ExtraDamage.DistanceDamagePair> adjust = extra.getDamageAdjust();
            if (adjust != null && !adjust.isEmpty()) {
                baseDamage = adjust.get(0).getDamage();
                effectiveRange = adjust.get(0).getDistance();
            }
        }
        if (adj != null) baseDamage += adj.getDamageAmount();
        float damage = (float) (baseDamage * dmgMul);
        if (cache != null) {
            try {
                LinkedList<ExtraDamage.DistanceDamagePair> pairs = cache.getCache("damage");
                if (pairs != null && !pairs.isEmpty()) damage = pairs.get(0).getDamage();
            } catch (Throwable ignored) {}
        }

        int rpm = mode == FireMode.BURST
                ? Math.max(data.getBurstData().getBpm(), 1)
                : data.getRoundsPerMinute(mode);
        if (cache != null && mode != FireMode.BURST) {
            try { Integer c = cache.getCache("rpm"); if (c != null) rpm = c; } catch (Throwable ignored) {}
        }

        int bulletAmt = bullet != null ? bullet.getBulletAmount() : 1;

        float headShot = extra != null ? extra.getHeadShotMultiplier() : 0;
        if (adj != null) headShot += adj.getHeadShotMultiplier();
        headShot = (float) (headShot * headMul);
        if (cache != null) {
            try { Float c = cache.getCache("head_shot"); if (c != null) headShot = c; } catch (Throwable ignored) {}
        }

        float armorIgnore = extra != null ? extra.getArmorIgnore() : 0;
        if (adj != null) armorIgnore += adj.getArmorIgnore();
        armorIgnore = (float) (armorIgnore * armorMul);
        if (cache != null) {
            try { Float c = cache.getCache("armor_ignore"); if (c != null) armorIgnore = c; } catch (Throwable ignored) {}
        }

        float knockback = bullet != null ? bullet.getKnockback() : 0;
        if (adj != null) knockback += adj.getKnockback();
        if (cache != null) {
            try { Float c = cache.getCache("knockback"); if (c != null) knockback = c; } catch (Throwable ignored) {}
        }

        put(s, "damage", "damage", damage, Unit.NONE, 1);
        put(s, "damage", "rpm", rpm, Unit.RPM, 1);
        put(s, "damage", "bullet_amount", bulletAmt, Unit.NONE, 1);
        put(s, "damage", "head_shot", headShot, Unit.MULTIPLIER, 1);
        put(s, "damage", "armor_ignore", armorIgnore * 100f, Unit.PERCENT, 1);
        put(s, "damage", "knockback", knockback, Unit.NONE, 1);

        // ---------- БАЛЛИСТИКА ----------
        float speed = bullet != null ? bullet.getSpeed() : 0;
        if (adj != null) speed += adj.getSpeed();
        if (cache != null) {
            try { Float c = cache.getCache("ammo_speed"); if (c != null) speed = c; } catch (Throwable ignored) {}
        }
        float bulletSpeed = (float) (speed * speedMul);

        if (cache != null) {
            try { Float c = cache.getCache("effective_range"); if (c != null) effectiveRange = c; } catch (Throwable ignored) {}
        }

        int pierce = bullet != null ? bullet.getPierce() : 0;
        if (cache != null) {
            try { Integer c = cache.getCache("pierce"); if (c != null) pierce = c; } catch (Throwable ignored) {}
        }

        float gravity = bullet != null ? bullet.getGravity() : 0;
        float friction = bullet != null ? bullet.getFriction() : 0;
        float life = bullet != null ? bullet.getLifeSecond() : 0;

        put(s, "ballistic", "bullet_speed", bulletSpeed, Unit.MPS, 1);
        put(s, "ballistic", "effective_range", effectiveRange, Unit.METERS, 1);
        put(s, "ballistic", "pierce", pierce, Unit.NONE, 1);
        put(s, "ballistic", "gravity", gravity, Unit.NONE, -1);
        put(s, "ballistic", "friction", friction, Unit.NONE, -1);
        put(s, "ballistic", "life", life, Unit.SECONDS, 1);

        // ---------- ТОЧНОСТЬ ----------
        Map<InaccuracyType, Float> inaccCache = null;
        if (cache != null) {
            try { inaccCache = cache.getCache("inaccuracy"); } catch (Throwable ignored) {}
        }
        float inStand = inacc(data, adj, inaccCache, InaccuracyType.STAND, false);
        float inMove = inacc(data, adj, inaccCache, InaccuracyType.MOVE, false);
        float inSneak = inacc(data, adj, inaccCache, InaccuracyType.SNEAK, false);
        float inLie = inacc(data, adj, inaccCache, InaccuracyType.LIE, false);
        float aimAcc = clamp((1f - inacc(data, adj, inaccCache, InaccuracyType.AIM, true)) * 100f, 0, 100);

        GunRecoil recoil = data.getRecoil();
        float pitch = recoilFrame(recoil != null ? recoil.getPitch() : null);
        float yaw = recoilFrame(recoil != null ? recoil.getYaw() : null);
        if (cache != null) {
            try {
                com.tacz.guns.api.modifier.ParameterizedCachePair<Float, Float> p = cache.getCache("recoil");
                if (p != null) {
                    pitch = (float) p.left().eval(pitch);
                    yaw = (float) p.right().eval(yaw);
                }
            } catch (Throwable ignored) {}
        }

        put(s, "accuracy", "aim_accuracy", aimAcc, Unit.PERCENT, 1);
        put(s, "accuracy", "inacc_stand", inStand, Unit.NONE, -1);
        put(s, "accuracy", "inacc_move", inMove, Unit.NONE, -1);
        put(s, "accuracy", "inacc_sneak", inSneak, Unit.NONE, -1);
        put(s, "accuracy", "inacc_lie", inLie, Unit.NONE, -1);
        put(s, "accuracy", "recoil_pitch", pitch, Unit.NONE, -1);
        put(s, "accuracy", "recoil_yaw", yaw, Unit.NONE, -1);
        put(s, "accuracy", "crawl_recoil_mul", data.getCrawlRecoilMultiplier(), Unit.MULTIPLIER, -1);

        GunRecoilPushData push = data.getRecoilPushData();
        if (cache != null) {
            try { GunRecoilPushData c = cache.getCache("recoil_push"); if (c != null) push = c; } catch (Throwable ignored) {}
        }
        if (push != null) {
            put(s, "accuracy", "push_ground", (float) push.getGroundStrength(), Unit.NONE, -1);
            put(s, "accuracy", "push_air", (float) push.getAirStrength(), Unit.NONE, -1);
            put(s, "accuracy", "push_sneak", (float) push.getSneakStrength(), Unit.NONE, -1);
            put(s, "accuracy", "push_crawl", (float) push.getCrawlStrength(), Unit.NONE, -1);
        }

        // ---------- ЭРГОНОМИКА ----------
        float aimTime = data.getAimTime();
        float weight = data.getWeight();
        if (cache != null) {
            try { Float c = cache.getCache("ads"); if (c != null) aimTime = c; } catch (Throwable ignored) {}
            try { Float c = cache.getCache("weight_modifier"); if (c != null) weight = c; } catch (Throwable ignored) {}
        }

        MoveSpeed move = data.getMoveSpeed();
        if (cache != null) {
            try { MoveSpeed c = cache.getCache("movement_speed"); if (c != null) move = c; } catch (Throwable ignored) {}
        }
        float moveBase = move != null ? move.getBaseMultiplier() : 0;
        float moveAim = move != null ? move.getAimMultiplier() : 0;
        float moveReload = move != null ? move.getReloadMultiplier() : 0;

        GunReloadData reload = data.getReloadData();
        GunReloadTime feed = reload != null ? reload.getFeed() : null;
        GunReloadTime cool = reload != null ? reload.getCooldown() : null;
        float reloadEmpty = feed != null ? feed.getEmptyTime() : 0;
        float reloadTact = feed != null ? feed.getTacticalTime() : 0;
        float coolEmpty = cool != null ? cool.getEmptyTime() : 0;
        float coolTact = cool != null ? cool.getTacticalTime() : 0;

        put(s, "ergo", "aim_time", aimTime, Unit.SECONDS, -1);
        put(s, "ergo", "draw_time", data.getDrawTime(), Unit.SECONDS, -1);
        put(s, "ergo", "put_away", data.getPutAwayTime(), Unit.SECONDS, -1);
        put(s, "ergo", "sprint_time", data.getSprintTime(), Unit.SECONDS, -1);
        put(s, "ergo", "reload_empty", reloadEmpty, Unit.SECONDS, -1);
        put(s, "ergo", "reload_tactical", reloadTact, Unit.SECONDS, -1);
        put(s, "ergo", "cooldown_empty", coolEmpty, Unit.SECONDS, -1);
        put(s, "ergo", "cooldown_tactical", coolTact, Unit.SECONDS, -1);
        put(s, "ergo", "bolt_action", data.getBoltActionTime(), Unit.SECONDS, -1);
        put(s, "ergo", "weight", weight, Unit.KG, -1);
        put(s, "ergo", "move_base", moveBase, Unit.NONE, 1);
        put(s, "ergo", "move_aim", moveAim, Unit.NONE, 1);
        put(s, "ergo", "move_reload", moveReload, Unit.NONE, 1);

        // ---------- БОЕЗАПАС ----------
        int ammoAmount = data.getAmmoAmount();
        if (stack != null) {
            try {
                ammoAmount = com.tacz.guns.util.AttachmentDataUtils.getAmmoCountWithAttachment(stack, data);
            } catch (Throwable ignored) {}
        }
        put(s, "ammo", "magazine", ammoAmount, Unit.NONE, 1);

        int[] extMag = data.getExtendedMagAmmoAmount();
        if (extMag != null) {
            for (int i = 0; i < extMag.length && i < 3; i++) {
                put(s, "ammo", "mag_tier" + (i + 1), extMag[i], Unit.NONE, 1);
            }
        }

        String feedType = reload != null && reload.getType() != null
                ? reload.getType().name().toLowerCase(Locale.ROOT) : "";
        String bolt = data.getBolt() != null ? data.getBolt().name().toLowerCase(Locale.ROOT) : "";
        text(t, "ammo", "feed_type", feedType);
        text(t, "ammo", "bolt_type", bolt);
        text(t, "ammo", "ammo_id", data.getAmmoId() != null ? data.getAmmoId().toString() : "");

        // ---------- ОСОБОЕ ----------
        ExplosionData exp = bullet != null ? bullet.getExplosionData() : null;
        if (exp != null && exp.isExplode()) {
            put(s, "special", "exp_radius", exp.getRadius(), Unit.METERS, 1);
            put(s, "special", "exp_damage", exp.getDamage(), Unit.NONE, 1);
            put(s, "special", "exp_delay", exp.getDelay(), Unit.SECONDS, -1);
            put(s, "special", "exp_destroy", exp.isDestroyBlock() ? 1 : 0, Unit.BOOL, 0);
        }
        Ignite ignite = bullet != null ? bullet.getIgnite() : null;
        if (ignite != null) {
            put(s, "special", "ignite_entity", ignite.isIgniteEntity() ? 1 : 0, Unit.BOOL, 0);
            put(s, "special", "ignite_block", ignite.isIgniteBlock() ? 1 : 0, Unit.BOOL, 0);
            if (ignite.isIgniteEntity()) {
                put(s, "special", "ignite_time", bullet.getIgniteEntityTime() / 20f, Unit.SECONDS, 1);
            }
        }
        if (bullet != null && bullet.hasTracerAmmo()) {
            put(s, "special", "tracer_interval", bullet.getTracerCountInterval(), Unit.NONE, 0);
        }

        GunHeatData heat = data.getHeatData();
        if (heat != null) {
            put(s, "special", "heat_max", heat.getHeatMax(), Unit.NONE, 1);
            put(s, "special", "heat_per_shot", heat.getHeatPerShot(), Unit.NONE, -1);
            put(s, "special", "heat_cooling", heat.getCoolingMultiplier(), Unit.MULTIPLIER, 1);
            put(s, "special", "heat_cool_delay", heat.getCoolingDelay() / 1000f, Unit.SECONDS, -1);
            put(s, "special", "overheat_time", heat.getOverHeatTime() / 1000f, Unit.SECONDS, -1);
        }

        BurstData burst = data.getBurstData();
        if (data.getFireModeSet() != null && data.getFireModeSet().contains(FireMode.BURST) && burst != null) {
            put(s, "special", "burst_count", burst.getCount(), Unit.NONE, 1);
            put(s, "special", "burst_bpm", burst.getBpm(), Unit.RPM, 1);
        }

        // ---------- СВОДКА ----------
        float dps = damage * bulletAmt * rpm / 60f;
        float dpsHead = dps * Math.max(headShot, 1f);
        float magDumpTime = rpm > 0 ? ammoAmount / (rpm / 60f) : 0;
        float fullReload = reloadEmpty + coolEmpty;
        float effSpeed = (float) (moveBase - weight * weightSpeed);
        float shotsToKill = damage > 0 ? (float) Math.ceil(20.0 / damage) : 0;
        float ttk = rpm > 0 && shotsToKill > 0 ? (shotsToKill - 1) * 60f / rpm : 0;

        put(s, "derived", "dps", dps, Unit.NONE, 1);
        put(s, "derived", "dps_head", dpsHead, Unit.NONE, 1);
        put(s, "derived", "mag_dump", magDumpTime, Unit.SECONDS, 1);
        put(s, "derived", "full_reload", fullReload, Unit.SECONDS, -1);
        put(s, "derived", "eff_speed", effSpeed, Unit.NONE, 1);
        put(s, "derived", "shots_to_kill", shotsToKill, Unit.NONE, -1);
        put(s, "derived", "ttk", ttk, Unit.SECONDS, -1);

        // ---------- ПРОЧЕЕ ----------
        GunMeleeData melee = data.getMeleeData();
        put(s, "other", "melee_dist", melee != null ? melee.getDistance() : 0, Unit.METERS, 1);
        put(s, "other", "melee_cd", melee != null ? melee.getCooldown() : 0, Unit.SECONDS, -1);
        put(s, "other", "crawl", data.isCanCrawl() ? 1 : 0, Unit.BOOL, 0);
        put(s, "other", "slide", data.canSlide() ? 1 : 0, Unit.BOOL, 0);

        // ---------- ОБЩЕЕ ----------
        text(t, "info", "gun_class", index.getType() != null ? index.getType() : "");
        text(t, "info", "fire_modes", fireModeList(data));
        text(t, "info", "active_mode", mode.name());
        int slots = 0;
        var allow = data.getAllowAttachments();
        if (allow != null) slots = allow.size();
        put(s, "info", "attach_slots", slots, Unit.NONE, 1);
        put(s, "info", "installed", attachments.size(), Unit.NONE, 0);

        return new GunStats(gunId, s, t, withAtt || (realStack != null && !attachments.isEmpty()));
    }

    private static void put(Map<String, Stat> map, String cat, String key, float v, Unit u, int better) {
        map.put(key, new Stat(cat, key, v, u, better));
    }

    private static void text(Map<String, TextStat> map, String cat, String key, String v) {
        map.put(key, new TextStat(cat, key, v));
    }

    private static FireMode pickFireMode(GunData data, ItemStack stack) {
        if (stack != null) {
            IGun iGun = IGun.getIGunOrNull(stack);
            if (iGun != null) {
                FireMode m = iGun.getFireMode(stack);
                if (m != null && m != FireMode.UNKNOWN) return m;
            }
        }
        var set = data.getFireModeSet();
        if (set == null || set.isEmpty()) return FireMode.SEMI;
        if (set.contains(FireMode.AUTO)) return FireMode.AUTO;
        if (set.contains(FireMode.SEMI)) return FireMode.SEMI;
        if (set.contains(FireMode.BURST)) return FireMode.BURST;
        return set.get(0);
    }

    private static String fireModeList(GunData data) {
        var set = data.getFireModeSet();
        if (set == null || set.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (FireMode m : set) {
            if (m == null || m == FireMode.UNKNOWN) continue;
            if (sb.length() > 0) sb.append(" / ");
            sb.append(m.name());
        }
        return sb.toString();
    }

    private static float inacc(GunData data, GunFireModeAdjustData adj,
                               Map<InaccuracyType, Float> cache, InaccuracyType type, boolean aim) {
        if (cache != null && cache.containsKey(type)) return cache.get(type);
        var map = data.getInaccuracy();
        if (map == null || !map.containsKey(type)) return 0;
        float v = data.getInaccuracy(type);
        if (adj != null) v += aim ? adj.getAimInaccuracy() : adj.getOtherInaccuracy();
        return v;
    }

    private static float recoilFrame(GunRecoilKeyFrame[] frames) {
        if (frames == null || frames.length == 0) return 0;
        float[] v = frames[0].getValue();
        if (v == null || v.length < 2) return 0;
        return Math.max(Math.abs(v[0]), Math.abs(v[1]));
    }

    private static double cfg(Double value, double fallback) {
        return value != null && !value.isNaN() ? value : fallback;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}