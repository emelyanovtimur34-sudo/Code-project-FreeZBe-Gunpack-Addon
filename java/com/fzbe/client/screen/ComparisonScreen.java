package com.fzbe.client.screen;

import com.fzbe.util.GunStatExtractor;
import com.fzbe.util.GunStatExtractor.GunStats;
import com.fzbe.util.GunStatExtractor.Stat;
import com.fzbe.util.GunStatExtractor.TextStat;
import com.fzbe.util.GunStatExtractor.Unit;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.GunDisplayInstance;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ComparisonScreen extends Screen {

    private static ItemStack stackA = ItemStack.EMPTY;
    private static ItemStack stackB = ItemStack.EMPTY;
    private static final Map<String, Boolean> CATEGORY_STATE = new LinkedHashMap<>();

    private boolean suppressFirstInput = true;

    private static final String[] CATEGORIES =
            {"info", "derived", "damage", "ballistic", "accuracy", "ergo", "ammo", "special", "other"};

    private static final List<String> ORDER = List.of(
            "gun_class", "fire_modes", "active_mode", "attach_slots", "installed",
            "dps", "dps_head", "mag_dump", "full_reload", "eff_speed", "shots_to_kill", "ttk",
            "damage", "rpm", "bullet_amount", "head_shot", "armor_ignore", "knockback",
            "bullet_speed", "effective_range", "pierce", "gravity", "friction", "life",
            "aim_accuracy", "inacc_stand", "inacc_move", "inacc_sneak", "inacc_lie",
            "recoil_pitch", "recoil_yaw", "crawl_recoil_mul",
            "push_ground", "push_air", "push_sneak", "push_crawl",
            "aim_time", "draw_time", "put_away", "sprint_time",
            "reload_empty", "reload_tactical", "cooldown_empty", "cooldown_tactical",
            "bolt_action", "weight", "move_base", "move_aim", "move_reload",
            "magazine", "mag_tier1", "mag_tier2", "mag_tier3", "feed_type", "bolt_type", "ammo_id",
            "exp_radius", "exp_damage", "exp_delay", "exp_destroy",
            "ignite_entity", "ignite_block", "ignite_time", "tracer_interval",
            "heat_max", "heat_per_shot", "heat_cooling", "heat_cool_delay", "overheat_time",
            "burst_count", "burst_bpm",
            "melee_dist", "melee_cd", "crawl", "slide"
    );

    private static final int C_PANEL   = 0xF01B1B1F;
    private static final int C_BAR     = 0xFF26262C;
    private static final int C_HEAD    = 0xFF2E2E36;
    private static final int C_SECTION = 0xFF33333D;
    private static final int C_ROW_A   = 0xFF212127;
    private static final int C_ROW_B   = 0xFF26262D;
    private static final int C_LINE    = 0xFF3C3C46;
    private static final int C_BORDER  = 0xFF50505C;
    private static final int C_TEXT    = 0xFFECECF2;
    private static final int C_DIM     = 0xFF8A8A96;
    private static final int C_MARK    = 0xFF6BE07A;
    private static final int C_ACCENT  = 0xFF6C8CD5;
    private static final int C_HOVER   = 0xFF3A3A52;

    private int px, py, pw, ph;
    private int searchY, ctrlY, catY, catRows, tableTop, footY;
    private int bodyTop, bodyH;

    private static final int ROW_H = 16;
    private static final int SECTION_H = 18;
    private static final int HEAD_H = 30;
    private static final int FOOT_H = 24;
    private static final int ICON = 16;

    private EditBox searchBox;
    private final List<Suggestion> suggestions = new ArrayList<>();
    private int selSuggestion = -1;
    private int scroll = 0;
    private int contentH = 0;

    private List<Row> rows = List.of();
    private GunStats statsA = GunStats.EMPTY;
    private GunStats statsB = GunStats.EMPTY;

    private record Suggestion(ResourceLocation id, Component name) {}

    private sealed interface Row permits Section, NumRow, TxtRow {}
    private record Section(String cat) implements Row {}
    private record NumRow(Stat def) implements Row {}
    private record TxtRow(TextStat def) implements Row {}

    public ComparisonScreen() {
        super(Component.translatable("gui.fzbe.compare.title"));
        for (String c : CATEGORIES) CATEGORY_STATE.putIfAbsent(c, true);
    }

    @Override
    protected void init() {
        super.init();
        layout();

        searchBox = new EditBox(font, px + 8, searchY, pw - 16, 18,
                Component.translatable("gui.fzbe.compare.search"));
        searchBox.setHint(Component.translatable("gui.fzbe.compare.search.hint"));
        searchBox.setResponder(this::updateSuggestions);
        addRenderableWidget(searchBox);

        int gap = 6;
        int bw = (pw - 16 - gap * 3) / 4;
        int bx = px + 8;
        addRenderableWidget(Button.builder(Component.translatable("gui.fzbe.compare.clear"), b -> {
            stackA = ItemStack.EMPTY; stackB = ItemStack.EMPTY; scroll = 0;
        }).bounds(bx, ctrlY, bw, 18).build());
        bx += bw + gap;
        addRenderableWidget(Button.builder(Component.translatable("gui.fzbe.compare.hand_a"), b -> fromHand(true))
                .bounds(bx, ctrlY, bw, 18).build());
        bx += bw + gap;
        addRenderableWidget(Button.builder(Component.translatable("gui.fzbe.compare.hand_b"), b -> fromHand(false))
                .bounds(bx, ctrlY, bw, 18).build());
        bx += bw + gap;
        addRenderableWidget(Button.builder(toggleAllLabel(), b -> toggleAllCategories())
                .bounds(bx, ctrlY, bw, 18).build());

        int cx = px + 8, cy = catY, maxX = px + pw - 8;
        for (String cat : CATEGORIES) {
            Component label = catLabel(cat);
            int w = font.width(label) + 14;
            if (cx + w > maxX) { cx = px + 8; cy += 20; }
            final String key = cat;
            addRenderableWidget(Button.builder(label, b -> {
                CATEGORY_STATE.put(key, !CATEGORY_STATE.get(key));
                scroll = 0;
                rebuildWidgets();
            }).bounds(cx, cy, w, 18).build());
            cx += w + 4;
        }

        setInitialFocus(searchBox);
    }

    private void layout() {
        pw = Math.min(width - 16, 760);
        ph = height - 16;
        px = (width - pw) / 2;
        py = 8;

        searchY = py + 8;
        ctrlY = searchY + 24;
        catY = ctrlY + 24;

        catRows = 1;
        int cx = px + 8, maxX = px + pw - 8;
        for (String cat : CATEGORIES) {
            int w = font.width(catLabel(cat)) + 14;
            if (cx + w > maxX) { cx = px + 8; catRows++; }
            cx += w + 4;
        }

        tableTop = catY + catRows * 20 + 4;
        footY = py + ph - 8 - FOOT_H;
        bodyTop = tableTop + HEAD_H;
        bodyH = Math.max(0, footY - 4 - bodyTop);
    }

    private Component catLabel(String cat) {
        boolean on = CATEGORY_STATE.getOrDefault(cat, true);
        return Component.literal(on ? "\u25A0 " : "\u25A1 ")
                .append(Component.translatable("gui.fzbe.compare.cat." + cat));
    }

    private boolean allOn() {
        for (String c : CATEGORIES) if (!CATEGORY_STATE.getOrDefault(c, true)) return false;
        return true;
    }

    private Component toggleAllLabel() {
        return Component.translatable(allOn()
                ? "gui.fzbe.compare.cat_all_off" : "gui.fzbe.compare.cat_all_on");
    }

    private void toggleAllCategories() {
        boolean target = !allOn();
        for (String c : CATEGORIES) CATEGORY_STATE.put(c, target);
        scroll = 0;
        rebuildWidgets();
    }

    private void fromHand(boolean toA) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack hand = mc.player.getMainHandItem();
        if (hand.getItem() instanceof IGun) {
            ItemStack copy = hand.copy();
            copy.setCount(1);
            if (toA) stackA = copy; else stackB = copy;
            scroll = 0;
        }
    }

    private void refresh() {
        statsA = stackA.isEmpty() ? GunStats.EMPTY : GunStatExtractor.getStats(stackA);
        statsB = stackB.isEmpty() ? GunStats.EMPTY : GunStatExtractor.getStats(stackB);

        Set<String> keys = new LinkedHashSet<>();
        for (String k : ORDER) {
            if (statsA.stats().containsKey(k) || statsB.stats().containsKey(k)
                    || statsA.texts().containsKey(k) || statsB.texts().containsKey(k)) keys.add(k);
        }
        for (String k : statsA.stats().keySet()) keys.add(k);
        for (String k : statsB.stats().keySet()) keys.add(k);
        for (String k : statsA.texts().keySet()) keys.add(k);
        for (String k : statsB.texts().keySet()) keys.add(k);

        List<Row> result = new ArrayList<>();
        for (String cat : CATEGORIES) {
            if (!CATEGORY_STATE.getOrDefault(cat, true)) continue;
            boolean headerDone = false;
            for (String key : keys) {
                Stat sn = pickNum(key);
                TextStat tn = pickTxt(key);
                String rowCat = sn != null ? sn.cat() : (tn != null ? tn.cat() : null);
                if (rowCat == null || !cat.equals(rowCat)) continue;
                if (!headerDone) { result.add(new Section(cat)); headerDone = true; }
                if (sn != null) result.add(new NumRow(sn));
                else result.add(new TxtRow(tn));
            }
        }
        rows = result;
        contentH = rows.size() * ROW_H + countSections() * (SECTION_H - ROW_H);
    }

    private int countSections() {
        int n = 0;
        for (Row r : rows) if (r instanceof Section) n++;
        return n;
    }

    private Stat pickNum(String key) {
        Stat s = statsA.stats().get(key);
        return s != null ? s : statsB.stats().get(key);
    }

    private TextStat pickTxt(String key) {
        TextStat t = statsA.texts().get(key);
        return t != null ? t : statsB.texts().get(key);
    }

    private void updateSuggestions(String query) {
        suggestions.clear();
        selSuggestion = -1;
        if (query == null || query.isEmpty()) return;

        String q = query.toLowerCase(Locale.ROOT);
        suggestions.addAll(TimelessAPI.getAllCommonGunIndex().stream()
                .map(Map.Entry::getKey)
                .filter(id -> id.toString().toLowerCase(Locale.ROOT).contains(q)
                        || displayName(id).getString().toLowerCase(Locale.ROOT).contains(q))
                .sorted((a, b) -> displayName(a).getString().compareToIgnoreCase(displayName(b).getString()))
                .limit(8)
                .map(id -> new Suggestion(id, displayName(id)))
                .collect(Collectors.toList()));
        if (!suggestions.isEmpty()) selSuggestion = 0;
    }

    private Component displayName(ResourceLocation id) {
        if (id == null) return Component.translatable("gui.fzbe.compare.empty_slot");
        var client = TimelessAPI.getClientGunIndex(id);
        if (client.isPresent()) {
            String key = client.get().getName();
            if (key != null && !key.isBlank()) {
                Component c = Component.translatable(key);
                if (!c.getString().equals(key)) return c;
            }
        }
        return Component.literal(id.getPath().replace('_', ' '));
    }

    private Component nameOf(GunStats s, ItemStack stack) {
        if (s.isEmpty()) return Component.translatable("gui.fzbe.compare.empty_slot");
        return displayName(s.id());
    }

    private ResourceLocation iconOf(ResourceLocation gunId) {
        if (gunId == null) return null;
        try {
            GunDisplayInstance d = TimelessAPI.getClientGunIndex(gunId)
                    .map(idx -> idx.getDefaultDisplay()).orElse(null);
            return d != null ? d.getSlotTexture() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private void drawIcon(GuiGraphics g, ResourceLocation gunId, int x, int y) {
        ResourceLocation tex = iconOf(gunId);
        if (tex == null) return;
        try {
            RenderSystem.enableDepthTest();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

            g.blit(tex, x, y, 0, 0, ICON, ICON, ICON, ICON);

            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        } catch (Throwable ignored) {}
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        layout();
        refresh();

        g.fill(px, py, px + pw, py + ph, C_PANEL);
        border(g, px, py, pw, ph, C_BORDER);
        g.fill(px + 4, ctrlY - 3, px + pw - 4, catY + catRows * 20 + 1, C_BAR);

        super.render(g, mx, my, pt);

        renderTable(g);
        renderFooter(g);

        if (!suggestions.isEmpty()) renderSuggestions(g, mx, my);
    }

    private void renderTable(GuiGraphics g) {
        int x = px + 8, w = pw - 16;
        Columns col = new Columns(x, w);

        g.fill(x, tableTop, x + w, tableTop + HEAD_H, C_HEAD);
        drawClipped(g, Component.translatable("gui.fzbe.compare.col.stat"),
                col.labelX, tableTop + 11, col.labelW, C_DIM);

        drawHeaderSlot(g, col.aX, col.aW, statsA, stackA);
        drawClipped(g, Component.translatable("gui.fzbe.compare.col.diff"),
                col.dX, tableTop + 11, col.dW, C_DIM);
        drawHeaderSlot(g, col.bX, col.bW, statsB, stackB);

        g.fill(x, tableTop + HEAD_H - 1, x + w, tableTop + HEAD_H, C_LINE);

        int maxScroll = Math.max(0, contentH - bodyH);
        scroll = clamp(scroll, 0, maxScroll);
        if (bodyH <= 0) return;

        g.enableScissor(x, bodyTop, x + w, bodyTop + bodyH);

        int y = bodyTop - scroll;
        boolean zebra = false;
        for (Row row : rows) {
            if (row instanceof Section sec) {
                if (visible(y, SECTION_H)) {
                    g.fill(x, y, x + w, y + SECTION_H, C_SECTION);
                    drawClipped(g, Component.translatable("gui.fzbe.compare.cat." + sec.cat())
                            .copy().withStyle(s -> s.withBold(true)), x + 6, y + 5, w - 12, C_ACCENT);
                    g.fill(x, y + SECTION_H - 1, x + w, y + SECTION_H, C_LINE);
                }
                y += SECTION_H;
                zebra = false;
                continue;
            }
            if (visible(y, ROW_H)) {
                g.fill(x, y, x + w, y + ROW_H, zebra ? C_ROW_A : C_ROW_B);
                if (row instanceof NumRow nr) drawNum(g, col, y, nr.def());
                else if (row instanceof TxtRow tr) drawTxt(g, col, y, tr.def());
            }
            y += ROW_H;
            zebra = !zebra;
        }

        g.disableScissor();

        if (maxScroll > 0) {
            int thumbH = Math.max(16, (int) ((float) bodyH / contentH * bodyH));
            int thumbY = bodyTop + (int) ((float) scroll / maxScroll * (bodyH - thumbH));
            g.fill(x + w - 3, bodyTop, x + w - 1, bodyTop + bodyH, 0xFF15151A);
            g.fill(x + w - 3, thumbY, x + w - 1, thumbY + thumbH, C_BORDER);
        }
    }

    private void drawHeaderSlot(GuiGraphics g, int x, int w, GunStats s, ItemStack stack) {
        boolean present = !s.isEmpty();
        int textX = x;
        if (present) {
            drawIcon(g, s.id(), x, tableTop + 3);
            textX = x + ICON + 4;
        }
        int avail = Math.max(0, w - (textX - x));
        drawClipped(g, nameOf(s, stack), textX, tableTop + 5, avail, present ? C_TEXT : C_DIM);
        if (present && s.hasAttachments()) {
            drawClipped(g, Component.translatable("gui.fzbe.compare.with_attachments"),
                    textX, tableTop + 17, avail, C_ACCENT);
        }
    }

    private boolean visible(int y, int h) {
        return y + h > bodyTop && y < bodyTop + bodyH;
    }

    private void drawNum(GuiGraphics g, Columns col, int y, Stat def) {
        boolean hasA = !statsA.isEmpty(), hasB = !statsB.isEmpty();
        float va = statsA.get(def.key()), vb = statsB.get(def.key());

        String sa = hasA ? format(va, def.unit()) : "\u2014";
        String sb = hasB ? format(vb, def.unit()) : "\u2014";
        String diff = "";
        boolean aWin = false, bWin = false;

        if (hasA && hasB) {
            if (va != vb) {
                float d = va - vb;
                diff = (d > 0 ? "+" : "") + format(d, def.unit());
                if (def.better() != 0) {
                    aWin = def.better() > 0 ? va > vb : va < vb;
                    bWin = !aWin;
                }
            } else diff = "=";
        }

        drawClipped(g, label(def.key()), col.labelX, y + 4, col.labelW, C_DIM);
        drawValue(g, sa, aWin, col.aX, y + 4, col.aW, hasA ? C_TEXT : C_DIM);
        drawClipped(g, Component.literal(diff), col.dX, y + 4, col.dW, C_DIM);
        drawValue(g, sb, bWin, col.bX, y + 4, col.bW, hasB ? C_TEXT : C_DIM);
    }

    private void drawTxt(GuiGraphics g, Columns col, int y, TextStat def) {
        boolean hasA = !statsA.isEmpty(), hasB = !statsB.isEmpty();
        String sa = hasA ? localize(statsA.text(def.key()), def.key()) : "\u2014";
        String sb = hasB ? localize(statsB.text(def.key()), def.key()) : "\u2014";
        String diff = (hasA && hasB) ? (sa.equals(sb) ? "=" : "\u2260") : "";

        drawClipped(g, label(def.key()), col.labelX, y + 4, col.labelW, C_DIM);
        drawClipped(g, Component.literal(sa), col.aX, y + 4, col.aW, hasA ? C_TEXT : C_DIM);
        drawClipped(g, Component.literal(diff), col.dX, y + 4, col.dW, C_DIM);
        drawClipped(g, Component.literal(sb), col.bX, y + 4, col.bW, hasB ? C_TEXT : C_DIM);
    }

    private Component label(String key) {
        return Component.translatable("gui.fzbe.compare.stat." + key);
    }

    private void drawValue(GuiGraphics g, String text, boolean win, int x, int y, int maxW, int color) {
        if (win) {
            g.drawString(font, "\u25B8", x, y, C_MARK, false);
            drawClipped(g, Component.literal(text), x + 8, y, maxW - 8, color);
        } else {
            drawClipped(g, Component.literal(text), x, y, maxW, color);
        }
    }

    private String localize(String raw, String statKey) {
        if (raw == null || raw.isEmpty()) return "\u2014";
        String key = "gui.fzbe.compare.value." + statKey + "." + raw.toLowerCase(Locale.ROOT);
        Component c = Component.translatable(key);
        return c.getString().equals(key) ? raw : c.getString();
    }

    private void renderFooter(GuiGraphics g) {
        int x = px + 8, w = pw - 16;
        g.fill(x, footY, x + w, footY + FOOT_H, C_HEAD);
        border(g, x, footY, w, FOOT_H, C_LINE);

        if (statsA.isEmpty() || statsB.isEmpty()) {
            drawClipped(g, Component.translatable("gui.fzbe.compare.hint"),
                    x + 8, footY + 8, w - 16, C_DIM);
            return;
        }

        int sa = 0, sb = 0, ties = 0;
        for (Row row : rows) {
            if (!(row instanceof NumRow nr)) continue;
            Stat def = nr.def();
            if (def.better() == 0) continue;
            float va = statsA.get(def.key()), vb = statsB.get(def.key());
            if (va == vb) { ties++; continue; }
            if (def.better() > 0 ? va > vb : va < vb) sa++; else sb++;
        }

        Component score = Component.translatable("gui.fzbe.compare.score", sa, sb, ties);
        drawClipped(g, score, x + 8, footY + 8, w / 2 - 12, C_TEXT);

        Component verdict;
        int vc;
        if (sa > sb) {
            verdict = Component.translatable("gui.fzbe.compare.verdict.best", displayName(statsA.id()));
            vc = C_MARK;
        } else if (sb > sa) {
            verdict = Component.translatable("gui.fzbe.compare.verdict.best", displayName(statsB.id()));
            vc = C_MARK;
        } else {
            verdict = Component.translatable("gui.fzbe.compare.verdict.tie");
            vc = C_DIM;
        }
        int vw = Math.min(font.width(verdict), w / 2 - 12);
        drawClipped(g, verdict, x + w - 8 - vw, footY + 8, w / 2 - 12, vc);
    }

    private void renderSuggestions(GuiGraphics g, int mx, int my) {
        int x = px + 8, w = pw - 16;
        int y = searchY + 19;
        int itemH = 22;
        int h = suggestions.size() * itemH;

        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x, y, x + w, y + h, 0xFA101014);
        border(g, x, y, w, h, C_BORDER);

        for (int i = 0; i < suggestions.size(); i++) {
            int iy = y + i * itemH;
            boolean hover = mx >= x && mx <= x + w && my >= iy && my < iy + itemH;
            if (i == selSuggestion || hover) g.fill(x + 1, iy + 1, x + w - 1, iy + itemH - 1, C_HOVER);

            Suggestion s = suggestions.get(i);
            drawIcon(g, s.id(), x + 4, iy + 3);
            int idW = Math.min(font.width(s.id().toString()), w / 3);
            drawClipped(g, s.name(), x + ICON + 10, iy + 7, w - idW - ICON - 26, C_TEXT);
            drawClippedRight(g, Component.literal(s.id().toString()), x + w - 8, iy + 7, idW, C_DIM);
        }
        g.pose().popPose();
    }

    @Override
    public boolean charTyped(char ch, int modifiers) {
        if (suppressFirstInput) {
            suppressFirstInput = false;
            if (searchBox != null && searchBox.isFocused()) {
                searchBox.setValue("");
                suggestions.clear();
                selSuggestion = -1;
                return true;
            }
        }
        return super.charTyped(ch, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        suppressFirstInput = false;
        if (!suggestions.isEmpty()) {
            int x = px + 8, w = pw - 16, y = searchY + 19;
            int h = suggestions.size() * 22;
            if (mx >= x && mx <= x + w && my >= y && my <= y + h) {
                int idx = (int) ((my - y) / 22);
                if (idx >= 0 && idx < suggestions.size()) {
                    pick(suggestions.get(idx).id(), btn == 1 || hasShiftDown());
                    return true;
                }
            }
            suggestions.clear();
            selSuggestion = -1;
        }
        return super.mouseClicked(mx, my, btn);
    }

    private void pick(ResourceLocation id, boolean toB) {
        ItemStack built = com.tacz.guns.api.item.builder.GunItemBuilder.create().setId(id).build();
        if (built.isEmpty()) return;
        if (toB) stackB = built; else stackA = built;
        scroll = 0;
        searchBox.setValue("");
        suggestions.clear();
        selSuggestion = -1;
    }

    @Override
    public boolean keyPressed(int code, int scan, int mods) {
        if (code == 256) return super.keyPressed(code, scan, mods);
        suppressFirstInput = false;
        if (!suggestions.isEmpty()) {
            if (code == 264) { selSuggestion = (selSuggestion + 1) % suggestions.size(); return true; }
            if (code == 265) { selSuggestion = (selSuggestion - 1 + suggestions.size()) % suggestions.size(); return true; }
            if (code == 257 || code == 335) {
                if (selSuggestion >= 0) pick(suggestions.get(selSuggestion).id(), hasShiftDown());
                return true;
            }
        }
        return super.keyPressed(code, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int max = Math.max(0, contentH - bodyH);
        scroll = clamp(scroll - (int) (delta * ROW_H), 0, max);
        return true;
    }

    private static final class Columns {
        final int labelX, labelW, aX, aW, dX, dW, bX, bW;
        Columns(int x, int w) {
            int pad = 6;
            int inner = w - pad * 2;
            labelW = (int) (inner * 0.30f);
            aW = (int) (inner * 0.26f);
            dW = (int) (inner * 0.18f);
            bW = inner - labelW - aW - dW;
            labelX = x + pad;
            aX = labelX + labelW + 4;
            dX = aX + aW + 4;
            bX = dX + dW + 4;
        }
    }

    private static String format(float v, Unit unit) {
        if (unit == Unit.BOOL) return v != 0 ? "\u2713" : "\u2717";
        String num = (v == Math.rint(v)) ? String.valueOf((int) v)
                : String.format(Locale.ROOT, "%.2f", v);
        return switch (unit) {
            case PERCENT -> num + "%";
            case SECONDS -> num + "s";
            case MS -> num + "ms";
            case MPS -> num + "m/s";
            case METERS -> num + "m";
            case KG -> num + "kg";
            case RPM -> num + "rpm";
            case MULTIPLIER -> "x" + num;
            default -> num;
        };
    }

    private void drawClipped(GuiGraphics g, Component text, int x, int y, int maxW, int color) {
        if (maxW <= 0) return;
        String s = text.getString();
        if (font.width(s) > maxW) {
            s = font.plainSubstrByWidth(s, Math.max(0, maxW - font.width("..."))) + "...";
        }
        g.drawString(font, s, x, y, color, false);
    }

    private void drawClippedRight(GuiGraphics g, Component text, int rightX, int y, int maxW, int color) {
        if (maxW <= 0) return;
        String s = text.getString();
        if (font.width(s) > maxW) {
            s = font.plainSubstrByWidth(s, Math.max(0, maxW - font.width("..."))) + "...";
        }
        g.drawString(font, s, rightX - font.width(s), y, color, false);
    }

    private static void border(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(v, hi)); }

    @Override public boolean isPauseScreen() { return false; }
}