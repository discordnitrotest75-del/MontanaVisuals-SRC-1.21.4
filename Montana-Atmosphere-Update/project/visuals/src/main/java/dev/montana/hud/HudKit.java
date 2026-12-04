package dev.montana.hud;

import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import java.util.*;
import java.util.function.Function;

/**
 * HUD panel kit after Arcanic's HudModule list panel and pill strips (GPLv3, arcanic-su/arcanic, hud/HudModule.java,
 * hud/HudElements.java), redrawn with Montana's R2D: a dark see-through plate with a soft shadow and a faint rim,
 * the panel's icon on an inset tile at the left, rows with the name at the left and the value on a white pill at the
 * right (a ring or bar for timers that warms to orange and red in the last 20 seconds), rows growing in and shrinking
 * away, the panel springing in, and a faint white glare crossing the HUD now and then.
 * All sizes are in Montana HUD units (one Arcanic unit = 1.5 here).
 */
public final class HudKit {
    private HudKit() {}

    public static final float RADIUS = 5, COL = 28, ROW = 19.5f, GAP = 2.2f;
    public static final int TEXT = 0xffeef0f3, MUTED = 0xff8d929b;
    private static final int TIMER_WARM = 0xffffaa00, TIMER_HOT = 0xffff4b4b;

    /** Is the HUD drawn with plates (Обычный) or bare (Минимализм)? */
    public static boolean plates() { return ThemeModule.I == null || !ThemeModule.I.hudStyle.is("Минимализм"); }
    static float opacity() { return ThemeModule.I == null ? .85f : ThemeModule.I.hudOpacity.f(); }

    /**
     * The plate (Arcanic look): a flat, partly see-through graphite fill, a hairline rim and a faint shadow. Small
     * corners, no gradients, no glare; "Непрозрачность HUD" sets how much of the world shows through.
     */
    public static void panel(float x, float y, float w, float h, float r) { if (plates()) plate(x, y, w, h, r); }
    public static void plate(float x, float y, float w, float h, float r) {
        r = Math.min(Math.min(w, h) / 2, Math.min(r, RADIUS) * (ThemeModule.I == null ? 1 : ThemeModule.I.rounded.f()));
        float o = opacity();
        R2D.shadow(x, y + 1, w, h, r, 6, Colors.withAlphaF(0x000000, .16f * o));
        if (ThemeModule.I != null && ThemeModule.I.needsHudBlur() && ThemeModule.I.hudGlass.on() && Blur.ready())
            R2D.glass(x, y, w, h, r, fill(.78f), 0, 0);
        else R2D.rect(x, y, w, h, r, fill(1));
        R2D.outline(x, y, w, h, r, 1, 0x17ffffff);
    }
    /** The plate colour at the current opacity (about 60 % at the default 0.85). */
    static int fill(float k) { return Colors.withAlphaF(0x101116, Math.min(.9f, (.30f + .35f * opacity()) * k)); }

    /** Kept for callers; the moving glare band was a gradient and is gone. */
    public static void glare(float x, float y, float w, float h, float r, float screenX) {}

    /** The icon tile down the left of a list panel. */
    public static void iconColumn(String icon, float col, float h) {
        float inset = 3.5f;
        if (plates()) R2D.rect(inset, inset, col - inset * 2, h - inset * 2, RADIUS - 2, 0x0dffffff);
        Icons.draw(icon, col / 2, h / 2, 12.5f, 0xffffffff);
    }

    // ------------------------------------------------------------------ timers
    static int timerColour(float s) {
        if (s < 0 || s >= 20) return 0xff000000;
        if (s <= 5) return TIMER_HOT;
        if (s <= 15) return Colors.lerp(TIMER_WARM, TIMER_HOT, (15 - s) / 10f);
        return Colors.lerp(0xff000000, TIMER_WARM, (20 - s) / 5f);
    }
    static float timerEmphasis(float s) { return s < 0 ? 0 : Math.max(0, Math.min(1, (20 - s) / 5f)); }
    public static String clock(int seconds) { int s = Math.max(0, seconds); return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }

    public static final int TIMER_NONE = 0, TIMER_RING = 1, TIMER_BAR = 2;
    private static final float NAME = 10.5f, BADGE = 8.8f;

    /** One row of a list panel. */
    public record Item(String key, ItemStack item, RegistryEntry<StatusEffect> effect, String name, String badge, int timer, float progress, float seconds, boolean dim, String group) {
        boolean icon() { return item != null || effect != null; }
        float badgeWidth() {
            float tw = Font.SEMIBOLD.width(badge, BADGE);
            return switch (timer) { case TIMER_RING -> Math.max(48, 27 + tw); case TIMER_BAR -> Math.max(52, 30 + tw); default -> Math.max(26, tw + 15); };
        }
        float width() { return 9 + (icon() ? 18 : 0) + Font.MEDIUM.width(name, NAME) + 8 + badgeWidth() + 9; }
    }

    /** Rows that grow in over 180 ms and shrink away over 350 ms; a row on its way out keeps its place. */
    public static final class Rows {
        static final class Row { Item item; float vis; boolean gone; Row(Item i) { item = i; } }
        private final List<Row> rows = new ArrayList<>();
        void sync(List<Item> items, float dt) {
            Map<String, Item> want = new LinkedHashMap<>();
            for (Item i : items) want.put(i.key(), i);
            Set<String> have = new HashSet<>();
            for (Row r : rows) { Item n = want.get(r.item.key()); if (n != null) { r.item = n; r.gone = false; have.add(n.key()); } else r.gone = true; }
            int at = 0;
            for (Item i : items) {
                if (!have.contains(i.key())) { Row r = new Row(i); rows.add(Math.min(at, rows.size()), r); }
                for (int j = 0; j < rows.size(); j++) if (rows.get(j).item.key().equals(i.key())) { at = j + 1; break; }
            }
            for (Iterator<Row> it = rows.iterator(); it.hasNext(); ) {
                Row r = it.next();
                if (r.gone) { r.vis -= dt / .35f; if (r.vis <= 0) it.remove(); }
                else r.vis = Math.min(1, r.vis + dt / .18f);
            }
        }
        boolean isEmpty() { return rows.isEmpty(); }
    }

    /** State of one list panel (kept by its HUD element). */
    public static final class ListState {
        final Rows rows = new Rows();
        float w = 100, h = 30, show;
        long last = System.nanoTime();
    }

    /**
     * The list panel: icon column, animated rows, section labels; eases to its size and springs in with a little
     * overshoot. Returns {width, height} for the element's frame.
     */
    public static float[] list(ListState st, String icon, String title, List<Item> list, float minWidth, float screenX) {
        long now = System.nanoTime();
        float dt = Math.min(.0667f, Math.max(0, (now - st.last) / 1e9f));
        st.last = now;
        st.rows.sync(list, dt);
        float content = 0, widest = 0; String group = null; boolean first = true;
        for (Rows.Row r : st.rows.rows) {
            float a = ease(r.vis); if (a < .03f) continue;
            Item it = r.item;
            if (it.group() != null && !it.group().equals(group)) { if (group != null) content += GAP * a; group = it.group(); content += 12 * a; first = true; }
            if (!first) content += GAP * a;
            content += ROW * a; first = false;
            widest = Math.max(widest, it.width());
        }
        float tw = COL + Math.max(widest, 9 + Font.SEMIBOLD.width(title, 10.5f) + 12);
        float targetW = Math.max(minWidth, tw), targetH = content > 0 ? content + 15 : 40;
        float ease = 1 - (float) Math.exp(-14 * dt);
        st.w += (targetW - st.w) * ease; st.h += (targetH - st.h) * ease;
        if (Math.abs(targetW - st.w) < .05f) st.w = targetW;
        if (Math.abs(targetH - st.h) < .05f) st.h = targetH;
        boolean open = !list.isEmpty();
        st.show = Math.max(0, Math.min(1, st.show + (open ? dt : -dt) / .35f));
        float t = st.show, out = 1 - t;
        float scale = open ? Anim.easeOutBack(t) : 1 - (2.70158f * out * out * out - 1.70158f * out * out);
        float w = st.w, h = st.h;
        if (scale <= .01f) return new float[]{w, h};
        R2D.push();
        R2D.translate(w / 2, h / 2); R2D.scale(scale); R2D.translate(-w / 2, -h / 2);
        float pa = R2D.alpha; R2D.alpha = pa * Math.min(1, scale * 1.4f);
        try {
            panel(0, 0, w, h, RADIUS);
            iconColumn(icon, COL, h);
            R2D.pushScissor(0, 0, w, h);
            float cw = w - COL;
            if (st.rows.isEmpty()) Font.SEMIBOLD.drawMid(title, COL + 9, h / 2, 10.5f, TEXT);
            float y = 7.5f; group = null; first = true;
            for (Rows.Row r : st.rows.rows) {
                float a = ease(r.vis); if (a < .03f) continue;
                Item it = r.item;
                if (it.group() != null && !it.group().equals(group)) {
                    if (group != null) y += GAP * a;
                    group = it.group();
                    Font.MEDIUM.drawMid(group, COL + 9, y + 6, 8.7f, Colors.withAlphaF(0xffffff, .45f * a * R2D.alpha));
                    y += 12 * a; first = true;
                }
                if (!first) y += GAP * a;
                row(it, COL, y, cw, a);
                y += ROW * a; first = false;
            }
            R2D.popScissor();
            glare(0, 0, w, h, RADIUS, screenX);
        } finally { R2D.alpha = pa; R2D.pop(); }
        return new float[]{w, h};
    }

    private static float ease(float v) { v = Math.max(0, Math.min(1, v)); return 1 - (1 - v) * (1 - v); }

    private static void row(Item it, float x, float y, float width, float a) {
        float cy = y + ROW / 2, nx = x + 9;
        float pa = R2D.alpha;
        if (it.icon()) {
            R2D.alpha = pa * a;
            if (it.effect() != null) effect(it.effect(), nx, cy - 6.5f, 13);
            else R2D.itemNoOverlay(it.item(), nx, cy - 6.5f, 13);
            R2D.alpha = pa;
            nx += 18;
        }
        float bw = it.badgeWidth(), bh = 15, bx = x + width - 9 - bw, by = cy - bh / 2;
        String name = Font.MEDIUM.trim(it.name(), NAME, Math.max(0, bx - 8 - nx));
        R2D.alpha = pa * a;
        Font.MEDIUM.drawMid(name, nx, cy, NAME, it.dim() ? Colors.withAlphaF(TEXT, .55f) : TEXT);
        float tw = Font.SEMIBOLD.width(it.badge(), BADGE);
        if (it.timer() == TIMER_NONE) {
            R2D.rect(bx, by, bw, bh, 3, it.dim() ? 0x0fffffff : 0x1fffffff);
            Font.SEMIBOLD.drawMid(it.badge(), bx + (bw - tw) / 2, cy, BADGE, it.dim() ? 0x80ffffff : TEXT);
            R2D.alpha = pa;
            return;
        }
        float sec = it.seconds(), e = timerEmphasis(sec);
        int timer = timerColour(sec);
        // flat translucent badge; the last 20 seconds tint it and the ink orange, then red
        R2D.rect(bx, by, bw, bh, 3, Colors.lerp(0x1fffffff, Colors.withAlpha(timer, 0x38), e));
        float p = Math.max(0, Math.min(1, it.progress())), tx;
        int ink = Colors.lerp(TEXT, Colors.lerp(timer | 0xff000000, 0xffffffff, .25f), e);
        if (it.timer() == TIMER_RING) {
            float rx = bx + 4 + 5.25f, ry = cy;
            R2D.ring(rx, ry, 4.6f, 1.6f, 0x2effffff);
            if (p > .004f) R2D.sector(rx, ry, 3.0f, 4.6f, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * p, Colors.withAlpha(ink, 0xd0));
            tx = rx + 5.25f + 4;
        } else {
            float rx = bx + 5, ry = cy - 2.1f;
            R2D.rect(rx, ry, 13.5f, 4.2f, 2.1f, 0x26ffffff);
            R2D.rect(rx, ry, Math.max(4.2f, 13.5f * p), 4.2f, 2.1f, Colors.withAlpha(ink, 0xd0));
            tx = rx + 13.5f + 4.5f;
        }
        Font.SEMIBOLD.drawMid(it.badge(), tx, cy, BADGE, ink);
        R2D.alpha = pa;
    }

    /** A status effect's icon, {@code size} units square. */
    public static void effect(RegistryEntry<StatusEffect> effect, float x, float y, float size) {
        var sprite = MinecraftClient.getInstance().getStatusEffectSpriteManager().getSprite(effect);
        R2D.flushVanilla();
        R2D.push(); R2D.translate(x, y); R2D.scale(size / 18f);
        Function<net.minecraft.util.Identifier, RenderLayer> layer = RenderLayer::getGuiTextured;
        R2D.ctx.drawSpriteStretched(layer, sprite, 0, 0, 18, 18, Colors.withAlphaF(0xffffff, R2D.alpha));
        R2D.ctx.draw();
        R2D.pop();
    }

    // ------------------------------------------------------------------ pill strips
    /** One pill of a strip: an icon (or the pixel M when {@code icon} is "M"), the value, a softer label. */
    public record Part(String icon, String value, String label) {}

    /** Pills side by side (Arcanic's coordinates / status strip). Returns {width, height}. */
    public static float[] strip(List<Part> parts, float screenX) { return strip(parts, screenX, 1, false); }

    /**
     * A strip at scale {@code k}. Separate (Раздельный): one small plate per part with a gap. Merged (Обычный, like
     * Rain / Fantasy Visuals): one plate, the parts divided by hairlines. Returns {width, height}.
     */
    public static float[] strip(List<Part> parts, float screenX, float k, boolean merged) {
        float h = 26 * k, cy = h / 2, size = 9.8f * k, icon = 11 * k, pad = 8 * k, gapIcon = 5.5f * k, gap = 4 * k;
        float space = Font.SEMIBOLD.width(" ", size), x = 0;
        float[] widths = new float[parts.size()];
        float total = 0;
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            boolean label = !p.label().isBlank();
            widths[i] = pad + icon + gapIcon + steady(p.value(), size) + (label ? space + Font.SEMIBOLD.width(p.label(), size) : 0) + pad;
            total += widths[i] + (i == parts.size() - 1 ? 0 : merged ? 0 : gap);
        }
        if (merged) panel(0, 0, total, h, RADIUS);
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            float w = widths[i], vw = steady(p.value(), size);
            boolean label = !p.label().isBlank();
            if (!merged) panel(x, 0, w, h, RADIUS);
            else if (i > 0) R2D.rect(x, h * .26f, 1, h * .48f, 0, 0x1affffff);
            float ix = x + pad;
            if (p.icon().equals("M")) PixelLogo.draw(ix - .5f * k, cy - icon / 2 - .5f * k, icon + k, 0xffffffff);
            else Icons.draw(p.icon(), ix + icon / 2, cy, icon, 0xffffffff);
            float tx = ix + icon + gapIcon;
            Font.SEMIBOLD.drawMid(p.value(), tx, cy, size, TEXT);
            if (label) Font.SEMIBOLD.drawMid(p.label(), tx + vw + space, cy, size, Colors.withAlphaF(TEXT, .55f));
            x += w + (i == parts.size() - 1 || merged ? 0 : gap);
        }
        return new float[]{total, h};
    }

    /** A width that does not breathe as the digits change. */
    public static float steady(String s, float size) {
        return Math.max(Font.SEMIBOLD.width(s, size), Font.SEMIBOLD.width(s.replaceAll("[0-9]", "0"), size));
    }
}
