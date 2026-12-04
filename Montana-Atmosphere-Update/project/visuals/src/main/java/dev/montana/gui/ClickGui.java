package dev.montana.gui;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.HudModule;
import dev.montana.modules.ThemeModule;
import dev.montana.modules.Cosmetics;
import dev.montana.modules.WorkInProgress;
import dev.montana.render.*;
import dev.montana.util.Sounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.function.BiConsumer;

/**
 * Montana click GUI.
 * <p>
 * Every interactive element registers a hit region while it is drawn. Clicks, drags and scrolling are always
 * resolved against the regions of the last frame from the top-most layer down, so a click can never reach an
 * element hidden behind a window or outside a scrolled area.
 */
public final class ClickGui extends Screen {
    // ------------------------------------------------------------------ palette
    // Montana look on Arcanic's layout: dark, slightly see-through surfaces, white type, white as the accent and a
    // soft white glow where the pointer is. No coloured accents in the menu itself; colours stay for user settings.
    static final int TEXT = 0xfff4f5f7, TEXT2 = 0xffa8adb6, MUTED = 0xff6f747d, LINE = 0x14ffffff, INK = 0xff0e0f12;
    static boolean blockStyle() { return false; }
    static float corner(float radius) { return radius * (ThemeModule.I == null ? 1 : Math.max(.35f, ThemeModule.I.rounded.f())); }
    static int acc() { return 0xffffffff; }
    static int acc2() { return 0xffd5d8de; }
    static int bg() { return Colors.withAlphaF(0x0b0c0f, .60f + .30f * (ThemeModule.I == null ? .6f : ThemeModule.I.panelOpacity.f())); }
    static int chrome() { return Colors.withAlphaF(0x07080a, .82f + .16f * (ThemeModule.I == null ? .6f : ThemeModule.I.panelOpacity.f())); }
    static int card() { return 0x0dffffff; }
    static int cardHover() { return 0x17ffffff; }
    static int field() { return 0x12ffffff; }
    static int hairline(int a) { return (Math.max(0, Math.min(255, a)) << 24) | 0xffffff; }
    /** Soft white glow around a shape, strength 0..1. */
    static void glow(float x, float y, float w, float h, float r, float k) { if (k > .01f) R2D.shadow(x, y, w, h, r, 10, Colors.withAlphaF(0xffffff, .10f * k)); }

    // ------------------------------------------------------------------ hit regions
    private record Region(float x, float y, float w, float h, float[] clip, Runnable click, BiConsumer<Float, Float> drag, ScrollHandler scroll, Runnable right, boolean blocker) {
        boolean contains(float px, float py) {
            if (px < x || py < y || px >= x + w || py >= y + h) return false;
            return clip == null || (px >= clip[0] && py >= clip[1] && px < clip[2] && py < clip[3]);
        }
    }
    interface ScrollHandler { void scroll(float amount); }

    private List<Region> regions = new ArrayList<>(), building = new ArrayList<>();
    private final ArrayDeque<float[]> clips = new ArrayDeque<>();
    private BiConsumer<Float, Float> activeDrag;
    private float mouseX, mouseY;

    private void addRegion(float x, float y, float w, float h, Runnable click, BiConsumer<Float, Float> drag, ScrollHandler scroll, Runnable right, boolean blocker) {
        building.add(new Region(x, y, w, h, clips.peek(), click, drag, scroll, right, blocker));
    }
    private void onClick(float x, float y, float w, float h, Runnable r) { addRegion(x, y, w, h, r, null, null, null, false); }
    private void onClick(float x, float y, float w, float h, Runnable r, Runnable right) { addRegion(x, y, w, h, r, null, null, right, false); }
    private void onDrag(float x, float y, float w, float h, BiConsumer<Float, Float> d) { addRegion(x, y, w, h, null, d, null, null, false); }
    private void onScroll(float x, float y, float w, float h, ScrollHandler s) { addRegion(x, y, w, h, null, null, s, null, false); }
    private void blocker(float x, float y, float w, float h) { addRegion(x, y, w, h, null, null, null, null, true); }
    private void clip(float x, float y, float w, float h) {
        float[] c = {x, y, x + w, y + h};
        float[] p = clips.peek();
        if (p != null) c = new float[]{Math.max(p[0], c[0]), Math.max(p[1], c[1]), Math.min(p[2], c[2]), Math.min(p[3], c[3])};
        clips.push(c);
        R2D.pushScissor(x, y, w, h);
    }
    private void unclip() { clips.pop(); R2D.popScissor(); }

    /** Is the point the top-most visible area of the given rect (nothing from a higher layer covers it)? */
    private boolean hover(float x, float y, float w, float h) {
        if (mouseX < x || mouseY < y || mouseX >= x + w || mouseY >= y + h) return false;
        float[] c = clips.peek();
        if (c != null && (mouseX < c[0] || mouseY < c[1] || mouseX >= c[2] || mouseY >= c[3])) return false;
        return !coveredByUpperLayer(mouseX, mouseY);
    }
    // windows drawn after the current layer (from last frame)
    private final List<float[]> upperLayers = new ArrayList<>();
    private int layer;
    private boolean coveredByUpperLayer(float px, float py) {
        for (float[] l : upperLayers) if (l[4] > layer && px >= l[0] && py >= l[1] && px < l[2] && py < l[3]) return true;
        return false;
    }
    private final List<float[]> nextLayers = new ArrayList<>();
    private void layerRect(float x, float y, float w, float h) { nextLayers.add(new float[]{x, y, x + w, y + h, layer}); }

    // ------------------------------------------------------------------ state
    private enum Page { MODULES, HUD_EDITOR, CONFIGS, THEMES }
    private static final float SIDE = 168f;
    /** The menu is drawn at 88 % of the chosen "Масштаб меню". */
    static final float MENU_SCALE = .88f;
    private boolean sideLayout;
    private float themeScroll, themeScrollTarget, cfgScroll, cfgScrollTarget;
    private static Page rememberedPage = Page.MODULES;
    private static Category rememberedCategory = Category.VISUALS;
    private static String rememberedSearch = "";
    private static float rememberedScroll;
    private static int rememberedVisualTab;
    private static int rememberedCosmeticsTab;
    private static final float[] rememberedCosmeticsScroll = new float[MenuState.COSMETIC_TABS];
    private Page page = rememberedPage;
    private Category category = rememberedCategory;
    private String search = rememberedSearch;
    private int visualTab = 0;
    private Object focus; // "search" | "config" | TextSetting
    private float scroll, scrollTarget;
    private float x, y, w, h;
    private final long opened = System.nanoTime();
    private long closing = -1;

    private Module selected;
    private float popX = Float.NaN, popY, popScroll, popScrollTarget, popAnim, popContentH;
    private Setting<?> expanded;
    private final Map<ModeSetting,Integer> choicePages=new HashMap<>();
    private final Map<Setting<?>, Float> expandAnim = new HashMap<>();
    private KeySetting listening;
    private String configName = ConfigManager.current == null ? "default" : ConfigManager.current;
    private final Map<ColorSetting, float[]> hsv = new HashMap<>();
    private boolean editSecond;
    private HudModule draggingHud;
    private float tabAnim = -1;
    private final Map<Module, Float> hoverAnim = new HashMap<>();
    private String toast;
    private long toastUntil;

    public ClickGui() { super(Text.literal("Montana Visuals"));
        if(ThemeModule.I!=null&&ThemeModule.I.rememberMenu.on()){scroll=scrollTarget=rememberedScroll;visualTab=Math.max(0,Math.min(4,rememberedVisualTab));cosmeticsTab=MenuState.tab(rememberedCosmeticsTab,cosmeticsScroll.length);MenuState.copyScroll(rememberedCosmeticsScroll,cosmeticsScroll);}
        else{page=Page.MODULES;category=Category.VISUALS;search="";scroll=scrollTarget=0;visualTab=0;}
        Sounds.play("ui_open", 1);
    }

    public boolean hudEditor() { return page == Page.HUD_EDITOR; }
    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}
    @Override protected void applyBlur() {}

    // ================================================================== render
    // Layout after Arcanic's menu (GPLv3, arcanic-su/arcanic, gui/ArcanicMenu.java): one centred panel, a sidebar
    // with grouped navigation and a sliding pill, a header with the search pill, compact module cards in columns,
    // a hover hint and the settings window beside the panel. Drawn with Montana's own R2D, fonts and icons.
    private static final String[] NAV_SYSTEM = {"Темы", "Конфиги", "Редактор HUD", "Клиент", "Telegram"};
    private static final String[] NAV_SYSTEM_ICONS = {"palette", "save", "move", "settings", "navigation"};
    private float navPillY = Float.NaN, navPillK;
    private String contentKey = "";
    private long contentAt = System.currentTimeMillis();
    private Module tipNow, tipLast, tipShown;
    private long tipAt;
    private float tipK;
    private float anchorY = Float.NaN;
    private boolean anchorLeft;

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        // a size smaller than the HUD scale by default: the menu takes less of the screen ("Масштаб меню" still applies)
        R2D.uiScale = ThemeModule.I.menuScale.f() * MENU_SCALE;
        R2D.begin(ctx);
        building = new ArrayList<>();
        nextLayers.clear();
        try {
            mouseX = R2D.mx(mx); mouseY = R2D.my(my);
            float sw = R2D.width(), sh = R2D.height();
            float t = Anim.clamp01((System.nanoTime() - opened) * ThemeModule.I.speed.f() / 360_000_000f);
            float open = 1 - (float) Math.pow(1 - t, 5);
            if (closing > 0) open = 1 - Anim.easeOutCubic((System.nanoTime() - closing) * ThemeModule.I.speed.f() / 160_000_000f);
            if (closing > 0 && open <= 0.01f) { super.close(); return; }
            R2D.alpha = Math.min(1, open * 1.3f);
            R2D.rect(0, 0, sw, sh, 0, page == Page.HUD_EDITOR ? 0x58000000 : Colors.withAlphaF(0x020304, ThemeModule.I.dim.f() * open));
            if (page != Page.HUD_EDITOR && ThemeModule.I.menuSnow.on()) MenuSnow.draw(sw, sh, open);
            if (ThemeModule.I.needsHudBlur()) Blur.capture();
            w = Math.min(820, sw - 40); h = Math.min(500, sh - 64);
            sideLayout = false;
            x = Math.round((sw - w) / 2); y = Math.round((sh - h) / 2);
            String key = page + ":" + category + ":" + visualTab + ":" + search.isBlank();
            if (!key.equals(contentKey)) { contentKey = key; contentAt = System.currentTimeMillis(); }
            R2D.push();
            if (page != Page.HUD_EDITOR) { R2D.translate(0, (1 - open) * 12); R2D.scaleAt(0.95f + 0.05f * open, sw / 2, sh / 2); }
            layer = 0;
            if (page == Page.HUD_EDITOR) drawHudEditor(sw, sh);
            else {
                panel(x, y, w, h, 10);
                blocker(x, y, w, h);
                boolean side = w >= 600 && h >= 330;
                sideLayout = side;
                float fullX = x, fullW = w;
                if (side) { drawGlassSidebar(); x += SIDE; w -= SIDE; drawGlassHeader(); }
                else drawHeader();
                if (page == Page.MODULES) { if (category == Category.COSMETICS && search.isBlank()) drawCosmetics(); else drawModules(); }
                else if (page == Page.THEMES) drawThemesPage();
                else drawConfigs();
                x = fullX; w = fullW;
            }
            if (page != Page.HUD_EDITOR && !sideLayout) drawDock(sw, sh);
            R2D.pop();
            if (selected != null && page != Page.HUD_EDITOR) { layer = 1; drawPopover(sw, sh, open); }
            else popAnim = 0;
            if (page == Page.MODULES) drawTooltip(sw, sh);
            drawToast(sw, sh);
        } finally {
            regions = building;
            upperLayers.clear();
            upperLayers.addAll(nextLayers);
            R2D.alpha = 1;
            R2D.end();
        }
    }

    private void panel(float px, float py, float pw, float ph, float r) {
        r = Math.min(Math.min(pw, ph) / 2, corner(r));
        R2D.shadow(px, py + 10, pw, ph, r, 32, 0x8c000000);
        // Frosted backdrop (plain blur, no refraction), then the dark see-through fill.
        if (ThemeModule.I.needsHudBlur() && Blur.ready()) R2D.glass(px, py, pw, ph, r, bg(), 0, 0);
        else R2D.rect(px, py, pw, ph, r, bg());
        R2D.outline(px, py, pw, ph, r, 1, hairline(22));
        R2D.rect(px + r, py, pw - 2 * r, 1, 0, 0x1affffff);
    }

    /** One sidebar entry: icon and title; hover lifts it a little to the right and shows a faint grip. */
    private void sideItem(String icon, String title, float iy, boolean active, Runnable r) {
        float ix = x + 10, iw = SIDE - 20, ih = 28;
        boolean hv = hover(ix, iy, iw, ih);
        String id = "nav:" + title;
        float hk = hoverAnim(id, hv && !active ? 1 : 0, 18);
        float sk = hoverAnim(id + ":on", active ? 1 : 0, 14);
        if (active) navTarget = iy;
        if (hk > .01f) { float pa = R2D.alpha; R2D.alpha = pa * hk; R2D.rect(ix, iy, iw, ih, corner(8), 0x0bffffff); Icons.draw("grip-vertical", ix + 6, iy + ih / 2, 10, MUTED); R2D.alpha = pa; }
        float shift = 7 * hk;
        int col = Colors.lerp(Colors.lerp(TEXT2, TEXT, hk), INK, sk);
        Icons.draw(icon, ix + 17 + shift, iy + ih / 2, 13, Colors.lerp(Colors.lerp(MUTED, TEXT2, hk), INK, sk));
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(title, 12, iw - 40), ix + 32 + shift, iy + ih / 2, 12, col);
        onClick(ix, iy, iw, ih, () -> { click(); r.run(); });
    }
    private float navTarget = Float.NaN;
    private final Map<String, Float> anims = new HashMap<>();
    private float hoverAnim(String id, float target, float speed) { float v = Anim.to(anims.getOrDefault(id, target), target, speed); anims.put(id, v); return v; }

    private void caps(String text, float cx, float cy, float size, int color) {
        String up = text.toUpperCase(Locale.ROOT);
        float track = Math.max(.6f, size * .12f);
        for (int i = 0; i < up.length(); i++) { String ch = up.substring(i, i + 1); Font.SEMIBOLD.drawMid(ch, cx, cy, size, color); cx += Font.SEMIBOLD.width(ch, size) + track; }
    }

    private void drawGlassSidebar() {
        float r = Math.min(Math.min(SIDE, h) / 2, corner(10));
        R2D.rect(x, y, SIDE, h, r, 0, 0, r, chrome());
        R2D.rect(x + SIDE - 1, y + 12, 1, h - 24, 0, 0x12ffffff);
        // brand: the pixel M on a soft glow, the name and a small tag
        PixelLogo.draw(x + 20, y + 20, 16, 0xffffffff);
        Font.BOLD.drawMid("Montana", x + 44, y + 28, 14.5f, TEXT);
        float bx = x + 49 + Font.BOLD.width("Montana", 14.5f), bw = Font.BOLD.width("VISUALS", 7) + 9;
        if (bx + bw < x + SIDE - 8) { R2D.rect(bx, y + 22, bw, 12, 3.5f, 0x1fffffff); R2D.outline(bx, y + 22, bw, 12, 3.5f, 1, 0x24ffffff); Font.BOLD.drawMidCentered("VISUALS", bx + bw / 2, y + 28, 7, TEXT2); }
        // the active pill slides between entries
        navTarget = Float.NaN;
        float pillX = x + 10, pillW = SIDE - 20, pillH = 28;
        if (!Float.isNaN(navPillY)) {
            float pa = R2D.alpha; R2D.alpha = pa * navPillK;
            R2D.shadow(pillX + 4, navPillY + 4, pillW - 8, pillH - 4, corner(8), 12, 0x2effffff);
            R2D.rect(pillX, navPillY, pillW, pillH, corner(8), 0xf2ffffff);
            R2D.alpha = pa;
        }
        float yy = y + 58;
        caps("Функции", x + 22, yy + 4, 8.5f, MUTED);
        yy += 13;
        for (Category c : Category.values()) {
            final Category cc = c;
            sideItem(c.icon, c.title, yy, page == Page.MODULES && category == c,
                    () -> { category = cc; page = Page.MODULES; scroll = scrollTarget = 0; search = ""; selected = null; });
            yy += 30;
        }
        yy += 10;
        caps("Система", x + 22, yy + 4, 8.5f, MUTED);
        yy += 13;
        for (int i = 0; i < NAV_SYSTEM.length; i++) {
            if (yy + 28 > y + h - 54) break;
            final int idx = i;
            boolean active = switch (i) { case 0 -> page == Page.THEMES; case 1 -> page == Page.CONFIGS; case 3 -> selected == ThemeModule.I; default -> false; };
            sideItem(NAV_SYSTEM_ICONS[i], NAV_SYSTEM[i], yy, active, () -> {
                switch (idx) {
                    case 0 -> { page = Page.THEMES; selected = null; themeScroll = themeScrollTarget = 0; }
                    case 1 -> { page = Page.CONFIGS; selected = null; }
                    case 2 -> { page = Page.HUD_EDITOR; selected = null; focus = null; }
                    case 3 -> openSettings(ThemeModule.I);
                    default -> dev.montana.util.SocialLinks.openTelegram();
                }
            });
            yy += 30;
        }
        navPillK = Anim.to(navPillK, Float.isNaN(navTarget) ? 0 : 1, 14);
        if (!Float.isNaN(navTarget)) navPillY = Float.isNaN(navPillY) ? navTarget : Anim.to(navPillY, navTarget, 16);
        // local profile at the foot
        float py = y + h - 46;
        if (yy < py - 4) {
            R2D.rect(x + 14, py - 8, SIDE - 28, 1, 0, 0x10ffffff);
            var mc = client;
            if (mc != null && mc.player != null) { R2D.shadow(x + 16, py + 4, 28, 28, corner(8), 8, 0x22ffffff); R2D.head(mc.player.getSkinTextures().texture(), x + 16, py + 2, 28, corner(8)); }
            else { R2D.rect(x + 16, py + 2, 28, 28, corner(8), 0x1effffff); Font.BOLD.drawMidCentered("M", x + 30, py + 16, 13, TEXT); }
            String nick = mc != null && mc.getSession() != null ? mc.getSession().getUsername() : "Player";
            Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(nick, 12, SIDE - 70), x + 52, py + 10, 12, TEXT);
            String tag = "Montana";
            float tw = Font.BOLD.width(tag, 7.5f) + 12;
            R2D.rect(x + 52, py + 18, tw, 13, 4, 0x1affffff); R2D.outline(x + 52, py + 18, tw, 13, 4, 1, 0x26ffffff);
            Font.BOLD.drawMidCentered(tag, x + 52 + tw / 2, py + 24.5f, 7.5f, TEXT2);
        }
    }

    private static String categorySubtitle(Category c) {
        return switch (c) {
            case VISUALS -> "Мир, погода, частицы и эффекты";
            case HUD -> "Элементы интерфейса поверх игры";
            case UTILITIES -> "Полезные функции и настройки клиента";
            case COSMETICS -> "Аксессуары, крылья и шапки";
            default -> "";
        };
    }

    private void drawGlassHeader() {
        String title, sub;
        if (page == Page.CONFIGS) { title = "Конфиги"; sub = "Сохранённые наборы модулей, настроек и HUD"; }
        else if (page == Page.THEMES) { title = "Темы"; sub = "Цвета интерфейса. Изменения применяются сразу"; }
        else if (!search.isBlank()) { title = "Поиск"; sub = "По всем разделам"; }
        else { title = category.title; sub = categorySubtitle(category); }
        float px = x + 22;
        Font.BOLD.drawMid(title, px, y + 27, 17, TEXT);
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(sub, 10.5f, w - 280), px, y + 46, 10.5f, MUTED);
        if (page == Page.MODULES) {
            float sw2 = Math.min(210, w * .4f), sx = x + w - sw2 - 20, sy = y + 16, sh2 = 30;
            boolean focused = "search".equals(focus), over = hover(sx, sy, sw2, sh2);
            float f = hoverAnim("search:f", focused ? 1 : 0, 14), hk = hoverAnim("search:h", over ? 1 : 0, 18);
            glow(sx, sy, sw2, sh2, corner(8), Math.max(f, hk * .6f));
            R2D.rect(sx, sy, sw2, sh2, corner(8), Colors.lerp(field(), cardHover(), Math.max(hk, f) * .7f));
            R2D.outline(sx, sy, sw2, sh2, corner(8), 1, Colors.lerp(hairline(16), 0x8cffffff, f));
            Icons.draw("search", sx + 16, sy + sh2 / 2, 12.5f, Colors.lerp(MUTED, TEXT2, Math.max(hk, f)));
            boolean empty = search.isEmpty();
            Font.MEDIUM.drawMid(Font.MEDIUM.trim(empty ? "Поиск" : search, 12, sw2 - 80), sx + 30, sy + sh2 / 2, 12, empty ? MUTED : TEXT);
            if (focused && caret()) R2D.rect(sx + 31 + (empty ? 0 : Font.MEDIUM.width(Font.MEDIUM.trim(search, 12, sw2 - 80), 12)), sy + 9, 1, sh2 - 18, 0, TEXT);
            if (!empty) {
                boolean xh = hover(sx + sw2 - 28, sy, 28, sh2);
                Icons.draw("x", sx + sw2 - 15, sy + sh2 / 2, 11, xh ? TEXT : MUTED);
                onClick(sx + sw2 - 28, sy, 28, sh2, () -> { search = ""; scroll = scrollTarget = 0; click(); });
            } else if (!focused) {
                float kw = Font.SEMIBOLD.width("Ctrl F", 9) + 10;
                R2D.rect(sx + sw2 - kw - 8, sy + 7, kw, 16, 4.5f, 0x12ffffff);
                R2D.outline(sx + sw2 - kw - 8, sy + 7, kw, 16, 4.5f, 1, 0x14ffffff);
                Font.SEMIBOLD.drawMidCentered("Ctrl F", sx + sw2 - kw / 2 - 8, sy + 15, 9, MUTED);
            }
            onClick(sx, sy, sw2 - (empty ? 0 : 28), sh2, () -> { focus = "search"; page = Page.MODULES; });
        }
        R2D.rect(x + 20, y + 62, w - 40, 1, 0, LINE);
    }

    /** Hover hint over a module card: the name, the description and the key, rising in after a short rest. */
    private void drawTooltip(float sw, float sh) {
        Module m = tipNow; tipNow = null;
        long now = System.currentTimeMillis();
        if (m != tipLast) { tipLast = m; tipAt = now; }
        boolean want = m != null && now - tipAt > 420 && selected == null && activeDrag == null && listening == null && closing < 0;
        tipK = Anim.to(tipK, want ? 1 : 0, want ? 12 : 24);
        if (want) tipShown = m;
        Module s = tipShown;
        if (s == null || tipK < .01f) return;
        String desc = description(s);
        if (desc == null || desc.isBlank()) return;
        float pad = 11, maxW = 260;
        List<String> lines = wrap(desc, 10.5f, maxW - pad * 2);
        float textW = Font.SEMIBOLD.width(s.name, 12);
        for (String l : lines) textW = Math.max(textW, Font.MEDIUM.width(l, 10.5f));
        String key = s.bind.get() != KeySetting.NONE ? "Клавиша  " + keyName(s.bind.get()) : null;
        float tw = Math.min(maxW, textW + pad * 2), th = pad + 14 + lines.size() * 14 + (key != null ? 17 : 0) + pad - 4;
        float tx = mouseX + 14, ty = mouseY + 16;
        if (tx + tw > sw - 6) tx = mouseX - tw - 10;
        if (ty + th > sh - 6) ty = mouseY - th - 8;
        ty += (1 - tipK) * 5;
        float pa = R2D.alpha; R2D.alpha = pa * tipK;
        R2D.shadow(tx, ty + 5, tw, th, corner(9), 16, 0x80000000);
        R2D.rect(tx, ty, tw, th, corner(9), 0xf0111216);
        R2D.outline(tx, ty, tw, th, corner(9), 1, hairline(26));
        float cy = ty + pad + 6;
        Font.SEMIBOLD.drawMid(s.name, tx + pad, cy, 12, TEXT); cy += 16;
        for (String l : lines) { Font.MEDIUM.drawMid(l, tx + pad, cy, 10.5f, TEXT2); cy += 14; }
        if (key != null) Font.MEDIUM.drawMid(key, tx + pad, cy + 3, 9.5f, MUTED);
        R2D.alpha = pa;
    }

    private static List<String> wrap(String text, float size, float maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (Font.MEDIUM.width(next, size) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(next);
        }
        if (line.length() > 0) out.add(line.toString());
        return out.size() > 5 ? out.subList(0, 5) : out;
    }

    /** Themes page: preset cards with a live mini preview of each palette (Involve "Presets" grid). */
    private void drawThemesPage() {
        String[] modes = ThemeModule.I.preset.modes;
        float top = y + (sideLayout ? 70 : 64), bottom = y + h - 12, left = x + 18, rw = w - 36;
        int cols = rw >= 520 ? 3 : 2;
        float gap = 10, cardW = (rw - gap * (cols - 1)) / cols, cardH = 86, rowH = cardH + gap;
        int rows = (modes.length + cols - 1) / cols;
        float content = 18 + rows * rowH + 64;
        float max = Math.max(0, content - (bottom - top));
        themeScrollTarget = Math.max(0, Math.min(max, themeScrollTarget));
        themeScroll = Anim.to(themeScroll, themeScrollTarget, 18);
        onScroll(x, top, w, bottom - top, a -> themeScrollTarget -= a * 60);
        clip(x + 6, top, w - 12, bottom - top);
        float base = top - themeScroll;
        Font.MEDIUM.drawMid("Пресеты", left + 2, base + 7, 10, MUTED);
        for (int i = 0; i < modes.length; i++) {
            String name = modes[i];
            float cx = left + (i % cols) * (cardW + gap), cy = base + 18 + (i / cols) * rowH;
            if (cy > bottom || cy + cardH < top) continue;
            boolean active = ThemeModule.I.preset.index() == i, hv = hover(cx, cy, cardW, cardH);
            int accent = 0xff000000 | themeAccent(name), surface = themeSurface(name);
            R2D.rect(cx, cy, cardW, cardH, corner(10), active ? 0x1cffffff : hv ? 0x14ffffff : 0x0bffffff);
            R2D.outline(cx, cy, cardW, cardH, corner(10), active ? 1.4f : 1, active ? 0xccffffff : 0x12ffffff);
            float px = cx + 6, py = cy + 6, pw = cardW - 12, ph = 54, sbw = pw * 0.27f;
            R2D.rect(px, py, pw, ph, corner(7), surface);
            R2D.rect(px, py, sbw, ph, corner(7), 0, 0, corner(7), 0x40000000);
            R2D.circle(px + 8, py + 8, 2.2f, accent);
            for (int k = 0; k < 3; k++) R2D.rect(px + 5, py + 18 + k * 9, sbw - 11, 2, 1, 0x55ffffff);
            float qx = px + pw * 0.33f, qw = pw * 0.62f;
            R2D.rect(qx, py + 8, qw, ph - 16, corner(5), 0x16ffffff);
            R2D.rect(qx + 8, py + 15, qw * 0.48f, 2.2f, 1.1f, 0xddffffff);
            R2D.rect(qx + 8, py + 24, qw * 0.40f, 2, 1, 0x70ffffff);
            R2D.rect(qx + 8, py + 32, qw * 0.44f, 2, 1, 0x70ffffff);
            R2D.rect(qx + qw - 22, py + 13, 14, 6, 3, accent);
            R2D.rect(qx + qw - 22, py + 23, 14, 5, 2.5f, 0x30ffffff);
            R2D.rect(qx + qw - 22, py + 31, 14, 5, 2.5f, 0x30ffffff);
            Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(name, 11, cardW - 36), cx + 10, cy + cardH - 13, 11, active ? TEXT : TEXT2);
            if (active) Icons.draw("check", cx + cardW - 16, cy + cardH - 13, 11, TEXT);
            final int index = i;
            onClick(cx, cy, cardW, cardH, () -> { ThemeModule.I.preset.setIndex(index); ConfigManager.saveState(); click(); });
        }
        float by = base + 18 + rows * rowH + 4;
        Font.MEDIUM.drawMid("Тонкая настройка", left + 2, by + 7, 10, MUTED);
        button("Цвета, стекло, размеры и анимации", left, by + 18, Math.min(290, rw), 32, false, () -> openSettings(ThemeModule.I));
        unclip();
    }

    private void drawHeader() {
        float cy = y + 30;
        PixelLogo.draw(x + 20, cy - 9, 18, acc());
        Font.BOLD.drawMid("Montana", x + 48, cy, 16, TEXT);
        float tx = x + 150;
        float activeX = 0, activeW = 0;
        for (Category c : Category.values()) {
            float tw = Font.SEMIBOLD.width(c.title, 14);
            boolean a = page == Page.MODULES && c == category;
            boolean hv = hover(tx - 8, y + 12, tw + 16, 36);
            Font.SEMIBOLD.drawMid(c.title, tx, cy, 14, a ? TEXT : hv ? TEXT2 : MUTED);
            if (a) { activeX = tx; activeW = tw; }
            final Category cc = c;
            onClick(tx - 8, y + 12, tw + 16, 36, () -> { category = cc; page = Page.MODULES; scroll = scrollTarget = 0; search = ""; click(); });
            tx += tw + 26;
        }
        if (activeW > 0) {
            if (tabAnim < 0) tabAnim = activeX;
            tabAnim = Anim.to(tabAnim, activeX, 16);
            if (blockStyle()) R2D.rect(tabAnim, y + 46, activeW, 3, 0, acc());
            else R2D.rect(tabAnim, y + 47, activeW, 2.2f, 1.1f, acc());
        }
        // search
        float sx = x + w - 250, sy = y + 15;
        boolean f = "search".equals(focus);
        R2D.rect(sx, sy, 160, 30, corner(8), f ? cardHover() : field());
        if (f) R2D.outline(sx, sy, 160, 30, corner(8), 1, Colors.withAlpha(acc(), 150));
        Icons.draw("search", sx + 16, sy + 15, 13, TEXT2);
        String shown = search.isEmpty() && !f ? "Поиск" : search + (f && caret() ? "|" : "");
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(shown, 12.5f, 125), sx + 29, sy + 15, 12.5f, search.isEmpty() && !f ? MUTED : TEXT);
        onClick(sx, sy, 160, 30, () -> { focus = "search"; page = Page.MODULES; });
        // theme + avatar
        float gx = x + w - 70;
        boolean gh = hover(gx - 15, sy, 30, 30);
        Icons.draw("settings", gx, sy + 15, 17, gh ? TEXT : TEXT2);
        onClick(gx - 15, sy, 30, 30, () -> openSettings(ThemeModule.I));
        var mc = client;
        if (mc != null && mc.player != null) R2D.head(mc.player.getSkinTextures().texture(), x + w - 46, sy + 1, 28, 8);
        else R2D.circle(x + w - 32, sy + 15, 14, 0xff2a2c31);
        R2D.circle(x + w - 21, sy + 26, 4.2f, 0xff0e0f12);
        R2D.circle(x + w - 21, sy + 26, 3, 0xff34d399);
        R2D.rect(x + 18, y + 58, w - 36, 1, 0, LINE);
    }

    private boolean caret() { return (System.currentTimeMillis() / 530) % 2 == 0; }

    private static boolean englishDescriptions() { return ThemeModule.I != null && ThemeModule.I.descriptionLanguage.is("English"); }
    private static String description(Module m) {
        if(!englishDescriptions()) return m.description;
        return switch(m.name) {
            case "Theme" -> "Interface colours, sizes, and animation";
            case "Custom Inventory" -> "Styled inventory and hotbar with vanilla controls";
            case "Animations" -> "Smooth chat and player list transitions";
            case "Atmosphere" -> "Local time, weather, and fog";
            case "Shaders" -> "Complementary Reimagined and Iris controls";
            case "Optimization" -> "Frame limiter and Montana effects budget";
            case "Render Tweaks" -> "Hide selected visual effects";
            case "Custom Hand" -> "Adjust hand position, scale, and rotation";
            case "Full Bright" -> "Increase lightmap brightness";
            case "Knife Skins" -> "Custom knife models and skins";
            case "Block Overlay" -> "Shader patterns on targeted blocks";
            case "Aspect Ratio" -> "Adjust the aspect ratio";
            case "Item Physics" -> "Adjust dropped item position and rotation";
            case "World Particles" -> "Particles placed in world coordinates";
            case "Realistic Rain & Ripples" -> "Wet puddles with soft ripples and rain atmosphere";
            case "Bunny Hop" -> "Air strafing in single-player only";
            case "Auto Command" -> "Send a chosen command periodically";
            case "Marks" -> "World markers and death location";
            case "PvP Safe" -> "Confirm before leaving during combat";
            case "Jump Circles" -> "Circles and hexagons on jump";
            case "Better Tab" -> "Numeric ping, more players and self highlight in TAB";
            case "Boss Bar" -> "Boss bar scale, position and hiding";
            case "Scoreboard" -> "Scoreboard scale, position, background and numbers";
            case "Better Chat" -> "Timestamps, stacked duplicates and longer chat history";
            case "Hit Effects" -> "Sparks, stars, hearts and rings on hit";
            case "Kill Effect" -> "Ghost, lightning or light pillar on kill";
            case "Target ESP" -> "Visible target highlight; respects line of sight";
            case "Totem Particles" -> "Replace vanilla totem particles";
            case "Trails" -> "Glowing trail behind the player";
            case "China Hat" -> "Glowing conical hat";
            case "Nimb" -> "Glowing halo above the player";
            case "Crosshair" -> "Custom crosshair with adjustable shape";
            case "Cosmetics" -> "Local Minecraft-style capes and wings";
            case "Dynamic Island" -> "Compact Montana panel and notifications";
            case "Media Player" -> "Windows media session; song data sent to LRCLIB";
            case "Target HUD" -> "Information about the target";
            case "HUD Indicators" -> "Movable FPS, CPS, clock and other indicators";
            case "Cooldowns" -> "Actual inventory item cooldowns";
            case "Effect Notify" -> "Potion effect notifications";
            case "Zoom" -> "Temporary zoom with hold or toggle binding";
            case "Toggle Sprint", "Auto Respawn" -> "Utility";
            default -> m instanceof HudModule ? "Movable HUD widget" : m.description;
        };
    }

    private List<Module> filtered() {
        String q = search.toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m == ThemeModule.I || m instanceof WorkInProgress || m instanceof dev.montana.hud.HudStats || m.category == null) continue;
            if (q.isEmpty() ? m.category != category : !(dev.montana.util.LayoutSearch.matches(m.name,q) || dev.montana.util.LayoutSearch.matches(description(m),q))) continue;
            if(q.isEmpty() && category==Category.VISUALS && visualTab>0 && visualGroup(m)!=visualTab)continue;
            out.add(m);
        }
        return out;
    }

    private static int visualGroup(Module m) {
        return switch(m.name){
            case "Hit Color", "Hit Effects", "Kill Effect", "Target ESP", "Crosshair", "Hit Bubble", "Totem Particles", "No HurtCam", "Combat Feedback", "Prediction", "Hitbox Visualizer", "Item Zones" -> 1;
            case "Atmosphere", "Shaders", "Motion Blur", "World Particles", "Realistic Rain & Ripples", "Block Overlay", "Item Physics", "Marks", "Snowfall", "Screen Bokeh" -> 2;
            case "Custom Hand", "HandFx", "Knife Skins", "China Hat", "Nimb", "Jump Circles", "Trails", "Player Glow", "Emotes", "Swing Animation" -> 3;
            default -> 4;
        };
    }
    private void drawVisualTabs(){
        String[] labels={"Все","PvP","Мир","Персонаж","Интерфейс"};float tx=x+20,ty=y+72;
        for(int i=0;i<labels.length;i++){final int index=i;float tw=Font.SEMIBOLD.width(labels[i],11)+22;boolean on=visualTab==i,hv=hover(tx,ty,tw,24);
            float k=hoverAnim("vt:"+i,on?1:0,14),hk=hoverAnim("vth:"+i,hv?1:0,18);
            if(k>.01f)R2D.shadow(tx,ty+2,tw,22,corner(7),10,Colors.withAlphaF(0xffffff,.16f*k));
            R2D.rect(tx,ty,tw,24,corner(7),Colors.lerp(Colors.lerp(field(),cardHover(),hk),0xf2ffffff,k));
            Font.SEMIBOLD.drawMidCentered(labels[i],tx+tw/2,ty+12,11,Colors.lerp(Colors.lerp(TEXT2,TEXT,hk),INK,k));
            onClick(tx,ty,tw,24,()->{visualTab=index;scroll=scrollTarget=0;click();});tx+=tw+6;
        }
    }

    private int cosmeticsTab; private final float[] cosmeticsScroll = new float[MenuState.COSMETIC_TABS];
    private void drawCosmetics() {
        Cosmetics cosmetics = ModuleManager.get(Cosmetics.class); if(cosmetics==null)return;
        float left=x+18, top=y+76, gap=8, cw=(w-36-gap*4)/5, ch=150, cy=top+73;
        Font.BOLD.drawMid("Косметика",left,top+4,16,TEXT);
        Font.MEDIUM.drawMid(cosmeticsTab==5?"Локальные танцы в F5 · H начать / остановить":cosmeticsTab==4?"Визуальное оружие от первого лица · скины и анимации в настройках":englishDescriptions()?"Local only, visible in third person (F5)":"Видно только тебе от третьего лица (F5)",left,top+26,11.5f,TEXT2);
        float atelierW=Math.min(240,Math.max(112,w-210)),atelierX=left+w-36-atelierW;
        R2D.rect(atelierX,top-8,atelierW,24,corner(7),hover(atelierX,top-8,atelierW,24)?cardHover():field());
        String atelierLabel="Atelier: "+(cosmetics.selectedStyle().startsWith("Atelier:")?cosmetics.selectedStyle().substring(9):"выбрать плащ");
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(atelierLabel,10.5f,atelierW-16),atelierX+8,top+4,10.5f,TEXT);
        onClick(atelierX,top-8,atelierW,24,()->{cosmetics.choose(dev.montana.cosmetics.CapeCatalog.next(cosmetics.selectedStyle(),false));ConfigManager.saveState();click();},()->{cosmetics.choose(dev.montana.cosmetics.CapeCatalog.next(cosmetics.selectedStyle(),true));ConfigManager.saveState();click();});
        String[] tabs={"Плащи","Голова","Очки","Рюкзаки","Оружие","Танцы","Одежда"};
        float tx=left;for(int j=0;j<tabs.length;j++){final int tab=j;float tw=Font.MEDIUM.width(tabs[j],11)+16;R2D.rect(tx,top+42,tw,22,corner(7),cosmeticsTab==j?(blockStyle()?0xff3b5032:Colors.withAlpha(acc(),80)):field());Font.MEDIUM.drawMid(tabs[j],tx+8,top+53,11,TEXT);onClick(tx,top+42,tw,22,()->{cosmeticsTab=tab;click();});tx+=tw+5;}
        String[] choices=switch(cosmeticsTab){case 1->new String[]{"Нет","Кепка","Корона","Венок","Шляпа","Кошачьи ушки","Кроличьи ушки","Рожки","Шапка","Шапка Санты","Рожки оленя","Наушники","Шляпа мага","Снежная корона","Колпак эльфа","Снеговик на голове"};case 2->new String[]{"Нет","Тёмные","Фиолетовые","Защитные"};case 3->new String[]{"Нет","Классический","Кристалл","Мини-рюкзак","Техно","Подарок","Мини-ёлка","Гирлянда","Шарф","Шарф: Север","Крипер-рюкзак","Пчела","Снеговик-рюкзак","Праздничные сани","Колокольчики"};case 4->new String[]{"Нет","Керамбит","Бабочка","Штык M9","Охотничий","Стилет","Леденец","Ледяной меч","Молот подарков","Посох снежинки"};case 5->dev.montana.cosmetics.EmoteCatalog.choices();case 6->new String[]{"Нет","Дождевик: Лёд","Дождевик: Графит","Парка: Север"};default->dev.montana.cosmetics.CapeCatalog.choices();};
        float areaBottom=y+h-47, areaHeight=Math.max(24,areaBottom-cy);
        int cols=4;cw=(w-36-gap*(cols-1))/cols;ch=92;
        int rows=(choices.length+cols-1)/cols;float maxScroll=Math.max(0,rows*(ch+gap)-gap-areaHeight);
        cosmeticsScroll[cosmeticsTab]=Math.max(0,Math.min(maxScroll,cosmeticsScroll[cosmeticsTab]));
        onScroll(left,cy,w-36,areaHeight,a->cosmeticsScroll[cosmeticsTab]=Math.max(0,Math.min(maxScroll,cosmeticsScroll[cosmeticsTab]-a*42)));
        clip(left,cy,w-36,areaHeight);
        for(int i=0;i<choices.length;i++){
            final int choiceIndex=i;final String choice=choices[i];float cx=left+(i%cols)*(cw+gap), yy=cy+(i/cols)*(ch+gap)-cosmeticsScroll[cosmeticsTab];
            if(yy+ch<cy||yy>areaBottom)continue;
            boolean active=cosmeticsTab==5?(i==0?(dev.montana.modules.Emotes.I==null||!dev.montana.modules.Emotes.I.playing()):(dev.montana.modules.Emotes.I!=null&&dev.montana.modules.Emotes.I.playing()&&dev.montana.modules.Emotes.I.selected().equals(choice))):cosmeticsTab==4?(i==0?(dev.montana.modules.KnifeSkinsModule.I==null||!dev.montana.modules.KnifeSkinsModule.I.isEnabled()):dev.montana.modules.KnifeSkinsModule.isModelEquipped(i-1)):(cosmeticsTab==0?cosmetics.selectedStyle():cosmetics.selectedSlot(cosmeticsTab)).equals(choice),hv=hover(cx,yy,cw,ch);
            R2D.rect(cx,yy,cw,ch,corner(10),hv?cardHover():card());if(active)R2D.outline(cx,yy,cw,ch,corner(10),1.5f,acc());
            String icon= i==0?"x":cosmeticsTab==1?"crown":cosmeticsTab==2?"glasses":cosmeticsTab==3?"backpack":cosmeticsTab==5?"sparkles":cosmeticsTab==4?"sword":"shirt";
            if(!SettingIcons.cosmetic(cosmeticsTab,choice,cx+cw/2,yy+24)) Icons.draw(icon,cx+cw/2,yy+24,23,active?acc():TEXT2);
            Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(choice,11,cw-10),cx+cw/2,yy+54,11,TEXT);
            Font.MEDIUM.drawMidCentered(active?"Выбрано":"Выбрать",cx+cw/2,yy+74,10,active?acc():MUTED);
            onClick(cx,Math.max(yy,cy),cw,Math.max(0,Math.min(yy+ch,areaBottom)-Math.max(yy,cy)),()->{if(cosmeticsTab==5){dev.montana.modules.Emotes.choose(choice);}else if(cosmeticsTab==4){if(choiceIndex==0)dev.montana.modules.KnifeSkinsModule.unequip();else dev.montana.modules.KnifeSkinsModule.equipModel(choiceIndex-1);}else if(cosmeticsTab==0)cosmetics.choose(choice);else cosmetics.chooseSlot(cosmeticsTab,choice);click();});
        }
        unclip();
        float by=y+h-39;R2D.rect(left,by,188,28,8,hover(left,by,188,28)?cardHover():field());
        Icons.draw("sliders-horizontal",left+16,by+14,14,TEXT2);Font.SEMIBOLD.drawMid(cosmeticsTab==5?"Настройки танцев":cosmeticsTab==4?"Настройки ножей":"Настройки косметики",left+31,by+14,11.5f,TEXT);
        onClick(left,by,188,28,()->openSettings(cosmeticsTab==5?dev.montana.modules.Emotes.I:cosmeticsTab==4?dev.montana.modules.KnifeSkinsModule.I:cosmetics));
        if(cosmeticsTab==4){
            float hx=left+201,hw=Math.min(154,Math.max(42,w-237));boolean hands=dev.montana.modules.KnifeSkinsModule.handsEnabled();
            R2D.rect(hx,by,hw,28,corner(7),hover(hx,by,hw,28)?cardHover():field());
            Icons.draw(hands?"circle-dot":"circle",hx+12,by+14,9,hands?acc():MUTED);
            Font.MEDIUM.drawMid(Font.MEDIUM.trim(hands?"Руки: ВКЛ":"Руки: ВЫКЛ",10.5f,hw-28),hx+23,by+14,10.5f,hands?TEXT:MUTED);
            onClick(hx,by,hw,28,()->{dev.montana.modules.KnifeSkinsModule.toggleHands();ConfigManager.saveState();click();});
        }else Font.MEDIUM.drawMid("Только на твоём клиенте",left+201,by+14,10.5f,MUTED);
    }
    private void drawCosmeticPreview(float x,float y,int i){
        if(i==0){Icons.draw("x",x,y,23,TEXT2);return;}
        int dark=i==1?0xff4e5967:i==2?0xff282a40:i==3?0xff48697c:0xff322f50;
        int light=i==1?0xffd1d9e4:i==2?0xff9d96d1:i==3?0xffb9e7ed:0xffa897d4;
        if(i<=2){R2D.rect(x-14,y-23,28,45,2,dark);R2D.rect(x-11,y-20,22,2,0,light);R2D.rect(x-3,y-12,6,20,0,light);R2D.rect(x-8,y-2,16,4,0,light);R2D.rect(x-10,y+15,20,2,0,light);}
        else {for(int side:new int[]{-1,1}){float a=x+(side<0?-29:3);R2D.rect(a,y-15,26,8,0,dark);for(int j=0;j<4;j++){float px=side<0?a+j*6:a+(3-j)*6;R2D.rect(px,y-7,5,17-j*2,0,light);}}}
    }

    private void drawModules() {
        List<Module> list = filtered();
        boolean showTabs = category == Category.VISUALS && search.isBlank(); if (showTabs) drawVisualTabs();
        float top = y + (showTabs ? 104 : 74), bottom = y + h - 12, left = x + 20, gap = 9;
        float areaW = w - 40;
        int cols = areaW >= 640 ? 3 : 2;
        float cw = (areaW - gap * (cols - 1)) / cols, ch = 40, rowH = ch + gap;
        float content = ((list.size() + cols - 1) / cols) * rowH;
        float max = Math.max(0, content - (bottom - top));
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scroll = Anim.to(scroll, scrollTarget, 18);
        onScroll(x, top, w, bottom - top, a -> scrollTarget -= a * 60);
        clip(x + 6, top - 4, w - 12, bottom - top + 4);
        long now = System.currentTimeMillis();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float cx = left + (i % cols) * (cw + gap), cy = top + 2 + (i / cols) * rowH - scroll;
            if (cy > bottom || cy + ch < top) continue;
            float app = Anim.easeOutCubic(Math.max(0, (now - contentAt - Math.min(i, 12) * 14L) / 240f));
            boolean hv = hover(cx, cy, cw, ch);
            if (hv) tipNow = m;
            float ha = hoverAnim.getOrDefault(m, 0f);
            ha = Anim.to(ha, hv ? 1 : 0, 18);
            hoverAnim.put(m, ha);
            m.toggleAnim = Anim.to(m.toggleAnim, m.isEnabled() ? 1 : 0, 14);
            boolean sel = m == selected;
            float sk = Math.max(ha, sel ? 1 : 0), r = corner(10);
            float pa = R2D.alpha; R2D.alpha = pa * app;
            R2D.push(); R2D.translate(0, (1 - app) * 6);
            glow(cx, cy, cw, ch, r, Math.max(ha, sel ? .8f : 0));
            R2D.rect(cx, cy, cw, ch, r, Colors.lerp(card(), cardHover(), sk));
            R2D.outline(cx, cy, cw, ch, r, 1, sel ? 0x80ffffff : Colors.lerp(hairline(14), hairline(36), ha));
            R2D.rect(cx + r, cy, cw - 2 * r, 1, 0, Colors.withAlphaF(0xffffff, .05f + .06f * ha));
            // right to left: toggle, settings dots, key chip
            float tgx = cx + cw - 12 - 34;
            toggle(tgx, cy + ch / 2 - 9, m.toggleAnim);
            float gx = tgx - 8 - 24;
            boolean settings = m.hasSettings();
            boolean dh = settings && hover(gx - 2, cy + 6, 28, ch - 12);
            if (settings) {
                float gk = hoverAnim("dots:" + m.name, dh || sel ? 1 : 0, 18);
                if (gk > .01f) R2D.rect(gx, cy + ch / 2 - 12, 24, 24, corner(6), Colors.withAlphaF(0xffffff, .09f * gk));
                Icons.draw("ellipsis", gx + 12, cy + ch / 2, 14, Colors.lerp(MUTED, TEXT, gk));
            }
            boolean waiting = listening == m.bind;
            String kl = waiting ? "Нажми клавишу" : m.bind.get() != KeySetting.NONE ? keyName(m.bind.get()) : "";
            float kwT = kl.isEmpty() ? 24 : Math.max(24, Font.SEMIBOLD.width(kl, 9.5f) + 14);
            float kw = hoverAnim("kw:" + m.name, kwT, 16);
            float kx = (settings ? gx - 4 : tgx - 8) - kw, ky = cy + ch / 2 - 11;
            boolean kh = hover(kx - 2, ky - 2, kw + 4, 26);
            if (!kl.isEmpty() || kh || waiting) {
                R2D.rect(kx, ky, kw, 22, corner(6), kh ? cardHover() : field());
                if (waiting) R2D.outline(kx, ky, kw, 22, corner(6), 1, Colors.withAlphaF(0xffffff, .55f + .35f * (float) (Math.sin(now / 220.0) * .5 + .5)));
            }
            R2D.pushScissor(kx, ky, kw, 22);
            if (kl.isEmpty()) { if (ha > .01f || kh) Icons.draw("keyboard", kx + kw / 2, ky + 11, 12, kh ? TEXT2 : MUTED); }
            else Font.SEMIBOLD.drawMidCentered(kl, kx + kw / 2, ky + 11, 9.5f, waiting ? TEXT : kh ? TEXT : TEXT2);
            R2D.popScissor();
            // icon and name
            Icons.draw(m.icon, cx + 21, cy + ch / 2, 13.5f, Colors.lerp(Colors.lerp(MUTED, TEXT2, ha), TEXT, m.toggleAnim));
            float nameW = kx - 10 - (cx + 36);
            Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(m.name, 12.5f, Math.max(20, nameW)), cx + 36, cy + ch / 2, 12.5f, Colors.lerp(Colors.lerp(TEXT2, TEXT, ha * .7f), TEXT, m.toggleAnim));
            R2D.pop();
            R2D.alpha = pa;
            if (app < .3f) continue;
            final Module mm = m; final float fcy = cy; final boolean leftCol = (i % cols) * 2 + 1 < cols;
            Runnable open = () -> { anchorY = fcy; anchorLeft = leftCol; openSettings(mm); };
            Runnable flip = () -> { mm.toggle(); Sounds.play(mm.isEnabled() ? Sounds.TOGGLE_ON : Sounds.TOGGLE_OFF, 1); };
            onClick(cx, cy, kx - cx - 2, ch, flip, settings ? open : null);
            onClick(kx - 2, cy, kw + 4, ch, () -> { click(); listening = listening == mm.bind ? null : mm.bind; }, () -> { mm.bind.set(KeySetting.NONE); listening = null; ConfigManager.saveState(); });
            if (settings) onClick(gx - 2, cy, 28, ch, open, open);
            onClick(tgx - 4, cy, cx + cw - tgx + 4, ch, flip, settings ? open : null);
        }
        unclip();
        if (list.isEmpty()) {
            Font.SEMIBOLD.drawMidCentered("Ничего не найдено", x + w / 2, top + 70, 13.5f, TEXT);
            Font.MEDIUM.drawMidCentered("Попробуй другое слово", x + w / 2, top + 90, 11, MUTED);
        }
        // soft fade at the clipped edges and a thin scrollbar
        if (max > 0) {
            float trackH = bottom - top, bh = Math.max(30, trackH * (bottom - top) / content), by = top + (trackH - bh) * (scroll / max);
            R2D.rect(x + w - 9, by, 3, bh, 1.5f, 0x30ffffff);
        }
    }

    /** Rounded-square switch, 34 x 18: grey when off, white with a dark knob and a soft glow when on. */
    static void toggle(float tx, float ty, float t) {
        float r = corner(6.5f);
        if (t > 0.01f) R2D.shadow(tx, ty, 34, 18, r, 8, Colors.withAlphaF(0xffffff, .22f * t));
        R2D.rect(tx, ty, 34, 18, r, Colors.lerp(0x24ffffff, 0xffffffff, t));
        if (t < .99f) R2D.outline(tx, ty, 34, 18, r, 1, Colors.withAlphaF(0xffffff, .10f * (1 - t)));
        float ks = 12 - 1.5f * (1 - t);
        float kx = tx + 3 + (34 - 6 - 12) * t + (12 - ks) / 2, ky = ty + 9 - ks / 2;
        R2D.rect(kx, ky, ks, ks, corner(4), Colors.lerp(0xff8a8f98, INK, t));
    }

    private void drawDock(float sw, float sh) {
        String[] icons = {"sliders-horizontal", "move", "map-pin", "folder-open", "palette"};
        String[] tips = {"Модули", "Редактор HUD", "Метки", "Конфигурации", "Тема"};
        float bw = 38, gap = 6, dw = icons.length * (bw + gap) - gap + 12, dh = 50;
        float dx = (sw - dw) / 2, dy = page == Page.HUD_EDITOR ? sh - dh - 26 : Math.min(sh - dh - 8, y + h + 14);
        panel(dx, dy, dw, dh, 13);
        blocker(dx, dy, dw, dh);
        for (int i = 0; i < icons.length; i++) {
            float bx = dx + 6 + i * (bw + gap), by = dy + 6;
            boolean active = (i == 0 && page == Page.MODULES) || (i == 1 && page == Page.HUD_EDITOR) || (i == 3 && page == Page.CONFIGS)
                    || (i == 2 && selected != null && selected.name.equals("Marks")) || (i == 4 && (page == Page.THEMES || selected == ThemeModule.I));
            boolean hv = hover(bx, by, bw, bw);
            if (active) { R2D.shadow(bx, by, bw, bw, 6, 9, Colors.withAlpha(acc(), 60)); R2D.rect(bx, by, bw, bw, 6, 0xf2ffffff); }
            else if (hv) R2D.rect(bx, by, bw, bw, 9, 0x18ffffff);
            Icons.draw(icons[i], bx + bw / 2, by + bw / 2, 17, active ? 0xffffffff : hv ? TEXT : TEXT2);
            if (hv) {
                float tw = Font.MEDIUM.width(tips[i], 11) + 16;
                R2D.rect(bx + bw / 2 - tw / 2, dy - 30, tw, 22, 6, 0xf0121316);
                Font.MEDIUM.drawMidCentered(tips[i], bx + bw / 2, dy - 19, 11, TEXT);
            }
            final int idx = i;
            onClick(bx, by, bw, bw, () -> {
                click();
                switch (idx) {
                    case 0 -> { page = Page.MODULES; }
                    case 1 -> { page = Page.HUD_EDITOR; selected = null; focus = null; }
                    case 2 -> { page = Page.MODULES; Module m = ModuleManager.get("Marks"); if (m != null) openSettings(m); }
                    case 3 -> { page = Page.CONFIGS; selected = null; }
                    case 4 -> { page = Page.THEMES; selected = null; themeScroll = themeScrollTarget = 0; }
                }
            });
        }
    }

    // ================================================================== settings popover
    private void openSettings(Module m) {
        click();
        if (selected == m) { selected = null; return; }
        selected = m; popScroll = popScrollTarget = 0; expanded = null; listening = null;
        if (focus instanceof TextSetting) focus = null;
        popAnim = 0;
        popX = Float.NaN;
    }

    private float popW() { return 300; }
    private static final float POP_GAP = 8;
    /** Which way the settings panel slides in: -1 from the left (it sits right of the panel), 1 from the right, 0 from below. */
    private float popFrom;

    private void drawPopover(float sw, float sh, float open) {
        Module m = selected;
        float pw = popW();
        popAnim = Anim.to(popAnim, 1, 16);
        // beside the main panel, on the side of the card it came from (Arcanic's module popup), level with the card
        if (Float.isNaN(popX)) {
            // the side nearest to the card: a card in the left column opens to the left of the panel, right column to the right
            boolean fitsR = x + w + POP_GAP + pw < sw - 6, fitsL = x - POP_GAP - pw > 6;
            boolean right = anchorLeft ? !fitsL : fitsR || !fitsL;
            if (right && fitsR) { popX = x + w + POP_GAP; popFrom = -1; }
            else if (!right && fitsL) { popX = x - POP_GAP - pw; popFrom = 1; }
            else { popX = x + w - pw - POP_GAP; popFrom = 0; }
            popY = Float.isNaN(anchorY) ? y : Math.max(y, anchorY - 6);
            anchorY = Float.NaN;
        }
        float maxH = Math.min(h + 64, sh - 40);
        float headH = 62;
        float ph = Math.min(maxH, headH + popContentH + 12);
        popX = Math.max(4, Math.min(sw - pw - 4, popX));
        popY = Math.max(4, Math.min(sh - ph - 4, popY));
        float px = popX, py = popY;
        float a = Anim.easeOutCubic(popAnim);
        float prevAlpha = R2D.alpha;
        R2D.alpha = prevAlpha * a;
        R2D.push();
        // slides out of the panel edge it is attached to (from below when it has to sit over the panel)
        if (popFrom != 0) R2D.translate(popFrom * (1 - a) * 18, 0); else R2D.translate(0, (1 - a) * 10);
        panel(px, py, pw, ph, 10);
        layerRect(px, py, pw, ph);
        blocker(px, py, pw, ph);
        // header (drag to move)
        onDrag(px, py, pw - 80, headH - 6, new BiConsumer<>() {
            float ox = Float.NaN, oy;
            public void accept(Float mx, Float my) { if (Float.isNaN(ox)) { ox = mx - popX; oy = my - popY; } popX = mx - ox; popY = my - oy; }
        });
        Icons.draw(m.icon, px + 24, py + 24, 16, acc());
        Font.BOLD.drawMid(Font.BOLD.trim(m.name, 15, pw - 130), px + 40, py + 24, 15, TEXT);
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(description(m), 11, pw - 36), px + 18, py + 45, 11, TEXT2);
        if (m != ThemeModule.I) {
            m.toggleAnim = Anim.to(m.toggleAnim, m.isEnabled() ? 1 : 0, 14);
            toggle(px + pw - 82, py + 15, m.toggleAnim);
            onClick(px + pw - 86, py + 8, 42, 32, m::toggle);
        }
        boolean xh = hover(px + pw - 38, py + 9, 28, 28);
        if (xh) R2D.rect(px + pw - 38, py + 10, 26, 26, 7, 0x16ffffff);
        Icons.draw("x", px + pw - 25, py + 23, 15, xh ? TEXT : TEXT2);
        onClick(px + pw - 40, py + 6, 32, 34, () -> { selected = null; click(); });
        R2D.rect(px + 14, py + headH - 2, pw - 28, 1, 0, LINE);
        // body
        float top = py + headH + 2, bottom = py + ph - 8;
        float max = Math.max(0, popContentH - (bottom - top));
        popScrollTarget = Math.max(0, Math.min(max, popScrollTarget));
        popScroll = Anim.to(popScroll, popScrollTarget, 18);
        onScroll(px, top, pw, bottom - top, am -> popScrollTarget -= am * 50);
        clip(px + 2, top, pw - 4, bottom - top);
        float cy = top + 6 - popScroll;
        float start = cy;
        if(m instanceof dev.montana.modules.CustomHand||m instanceof dev.montana.modules.SwingAnimation||m instanceof dev.montana.modules.HandFx){
            R2D.rect(px+10,cy,pw-20,70,8,field());
            var item=client.player==null?net.minecraft.item.Items.DIAMOND_SWORD.getDefaultStack():client.player.getMainHandStack();
            if(item.isEmpty())item=net.minecraft.item.Items.DIAMOND_SWORD.getDefaultStack();
            R2D.itemNoOverlay(item,px+25,cy+9,50);Font.SEMIBOLD.drawMid("Предмет в руке",px+88,cy+25,12,TEXT);Font.MEDIUM.drawMid("Текущая модель",px+88,cy+45,10,TEXT2);cy+=78;
        }
        List<Setting<?>> list = new ArrayList<>();
        if (m != ThemeModule.I) list.add(m.bind);
        for (Setting<?> s : m.settings) if (s.isVisible()) list.add(s);
        String group = null;
        for (Setting<?> s : list) {
            if (s.group != null && !s.group.equals(group)) {
                group = s.group;
                Font.SEMIBOLD.drawMid(group.toUpperCase(Locale.ROOT), px + 18, cy + 12, 10, MUTED);
                cy += 24;
            }
            cy += drawSetting(s, px + 10, cy, pw - 20);
            cy += 4;
        }
        popContentH = cy - start + 6;
        unclip();
        if (max > 0) {
            float trackH = bottom - top, bh = Math.max(24, trackH * trackH / popContentH), by = top + (trackH - bh) * (popScroll / max);
            R2D.rect(px + pw - 6, by, 2.5f, bh, 1.2f, 0x30ffffff);
        }
        R2D.pop();
        R2D.alpha = prevAlpha;
    }

    private float expandOf(Setting<?> s) {
        float v = expandAnim.getOrDefault(s, 0f);
        v = Anim.to(v, expanded == s ? 1 : 0, 16);
        if (v == 0 && expanded != s) expandAnim.remove(s); else expandAnim.put(s, v);
        return v;
    }

    private static int themeAccent(String name){return name.equals("Новогодняя")?0xff5a6a:name.equals("Midnight")?0x9aa8c6:0x80b9dd;}
    private static int themeSurface(String name){return name.equals("Новогодняя")?0xff16233a:name.equals("Midnight")?0xff0c101b:0xff181d26;}

    /** Compact theme cards, matching the graphite/glass dashboard reference. */
    private float drawThemePicker(float rx, float ry, float rw) {
        Font.MEDIUM.drawMid("ПРЕСЕТЫ", rx + 8, ry + 8, 9, MUTED);
        float gap = 7, cardH = 56, rowH = 62, columns = 2;
        float cardW = (rw - gap) / columns;
        int rows = (ThemeModule.I.preset.modes.length + 1) / 2;
        for (int i = 0; i < ThemeModule.I.preset.modes.length; i++) {
            String name = ThemeModule.I.preset.modes[i];
            float cx = rx + (i % 2) * (cardW + gap);
            float cy = ry + 18 + (i / 2) * rowH;
            int accent = themeAccent(name);
            boolean active = ThemeModule.I.preset.index() == i;
            R2D.rect(cx, cy, cardW, cardH, 7, active ? 0x40ffffff : card());
            R2D.rect(cx + 5, cy + 5, cardW - 10, 30, 5, themeSurface(name));
            R2D.rect(cx + 8, cy + 8, 11, 24, 3, Colors.withAlpha(accent, 72));
            R2D.rect(cx + 23, cy + 10, Math.max(12, cardW - 54), 3, 1.5f, 0xaaffffff);
            R2D.rect(cx + 23, cy + 17, Math.max(10, cardW - 65), 2, 1, 0x55ffffff);
            R2D.rect(cx + cardW - 25, cy + 16, 14, 6, 3, accent);
            Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(name, 10.5f, cardW - 12), cx + cardW / 2, cy + 45, 10.5f, active ? TEXT : TEXT2);
            if (active) R2D.outline(cx, cy, cardW, cardH, 7, 1.2f, Colors.withAlpha(accent, 210));
            final int index = i;
            onClick(cx, cy, cardW, cardH, () -> {
                ThemeModule.I.preset.setIndex(index);
                ConfigManager.saveState();
                click();
            });
        }
        return 18 + rows * rowH;
    }

    /** Draws one setting row, returns its height. */
    private float drawSetting(Setting<?> s, float rx, float ry, float rw) {
        boolean hv = hover(rx, ry, rw, 32);
        if (s instanceof BoolSetting b) {
            b.toggleAnim = Anim.to(b.toggleAnim, b.on() ? 1 : 0, 16);
            rowBg(rx, ry, rw, 34, hv);
            label(s, rx, ry + 17);
            toggle(rx + rw - 46, ry + 8, b.toggleAnim);
            onClick(rx, ry, rw, 34, () -> { b.toggle(); Sounds.play(b.on() ? Sounds.TOGGLE_ON : Sounds.TOGGLE_OFF, 1); });
            return 34;
        }
        if (s instanceof NumberSetting slot && selected instanceof dev.montana.modules.FastSwap && (s.name.equals("Слот A")||s.name.equals("Слот B"))) {
            rowBg(rx,ry,rw,65,hv);label(s,rx,ry+15);float bw=(rw-24-8*3)/9;
            for(int i=0;i<9;i++){final int value=i+1;float xx=rx+12+i*(bw+3);boolean on=slot.i()==value;
             R2D.rect(xx,ry+29,bw,26,5,on?Colors.withAlpha(acc(),75):field());
             Font.SEMIBOLD.drawMidCentered(""+value,xx+bw/2,ry+42,11,on?TEXT:TEXT2);
             onClick(xx,ry+29,bw,26,()->{slot.set((double)value);click();});
            }return 65;
        }
        if (s instanceof NumberSetting n) {
            rowBg(rx, ry, rw, 46, hover(rx, ry, rw, 46));
            label(s, rx, ry + 15);
            Font.SEMIBOLD.drawMidRight(n.display(), rx + rw - 12, ry + 15, 12, TEXT);
            float tx = rx + 12, tw = rw - 24, ty = ry + 33;
            if (Float.isNaN(n.drawValue)) n.drawValue = (float) n.norm();
            n.drawValue = Anim.to(n.drawValue, (float) n.norm(), 22);
            R2D.rect(tx, ty - 2, tw, 4, 2, 0x24ffffff);
            R2D.rect(tx, ty - 2, Math.max(4, tw * n.drawValue), 4, 2, acc());
            float kx = tx + tw * n.drawValue;
            R2D.shadow(kx - 6, ty - 6, 12, 12, corner(4), 8, 0x50ffffff);
            R2D.rect(kx - 5.5f, ty - 5.5f, 11, 11, corner(4), 0xffffffff);
            R2D.rect(kx - 2, ty - 2, 4, 4, 1.2f, INK);
            onDrag(rx, ry + 22, rw, 24, (mx, my) -> n.set(n.min + Math.max(0, Math.min(1, (mx - tx) / tw)) * (n.max - n.min)));
            return 46;
        }
        if (s == ThemeModule.I.preset) return drawThemePicker(rx, ry, rw);
        if (s instanceof ModeSetting md) {
            float e=expandOf(s);int pages=(md.modes.length+5)/6;
            int page=Math.min(pages-1,choicePages.getOrDefault(md,md.index()/6));
            int start=page*6,amount=Math.min(6,md.modes.length-start),rows=(amount+1)/2;
            float listH=rows*32+8+(pages>1?28:0),total=34+listH*Anim.easeOutCubic(e);
            rowBg(rx,ry,rw,total,hv||e>0);label(s,rx,ry+17);
            String current=Font.MEDIUM.trim(md.get(),11,Math.min(132,rw*.43f));
            Font.MEDIUM.drawMidRight(current,rx+rw-30,ry+17,11,acc2());
            Icons.draw("chevron-down",rx+rw-16,ry+17,12,TEXT2);
            onClick(rx,ry,rw,34,()->{if(expanded!=s)choicePages.put(md,md.index()/6);expanded=expanded==s?null:s;click();});
            if(e>.01f){clip(rx,ry+34,rw,total-34);float cellW=(rw-20)/2;
             for(int j=0;j<amount;j++){final int idx=start+j;float xx=rx+6+(j%2)*(cellW+8),yy=ry+38+(j/2)*32;boolean on=md.index()==idx;
              R2D.rect(xx,yy,cellW,27,6,on?Colors.withAlpha(acc(),50):field());
              if(on)R2D.outline(xx,yy,cellW,27,6,1,Colors.withAlpha(acc(),130));
              Font.MEDIUM.drawMidCentered(Font.MEDIUM.trim(md.modes[idx],11,cellW-12),xx+cellW/2,yy+13.5f,11,on?TEXT:TEXT2);
              if(expanded==s&&e>.98f)onClick(xx,yy,cellW,27,()->{md.setIndex(idx);click();});
             }
             if(pages>1){float yy=ry+rows*32+40;final int pg=page;
              Font.MEDIUM.drawMidCentered((page+1)+" / "+pages,rx+rw/2,yy+10,10,TEXT2);
              Icons.draw("chevron-left",rx+22,yy+10,12,TEXT);Icons.draw("chevron-right",rx+rw-22,yy+10,12,TEXT);
              if(expanded==s&&e>.98f){onClick(rx+6,yy,rw*.3f,22,()->choicePages.put(md,Math.max(0,pg-1)));onClick(rx+rw*.7f,yy,rw*.3f-6,22,()->choicePages.put(md,Math.min(pages-1,pg+1)));}
             }unclip();
            }return total;
        }

        if (s instanceof MultiSetting ms) {
            float e = expandOf(s);
            float listH = ms.options.length * 26 + 8;
            float total = 34 + listH * Anim.easeOutCubic(e);
            rowBg(rx, ry, rw, total, hv || e > 0);
            label(s, rx, ry + 17);
            String v = ms.get().size() + " / " + ms.options.length;
            Font.MEDIUM.drawMidRight(v, rx + rw - 32, ry + 17, 12, TEXT2);
            R2D.push();
            R2D.rotateAt(180 * Anim.easeOutCubic(e), rx + rw - 20, ry + 17);
            Icons.draw("chevron-down", rx + rw - 20, ry + 17, 12, TEXT2);
            R2D.pop();
            onClick(rx, ry, rw, 34, () -> { expanded = expanded == s ? null : s; click(); });
            if (e > 0.01f) {
                clip(rx, ry + 34, rw, total - 34);
                for (int i = 0; i < ms.options.length; i++) {
                    float oy = ry + 36 + i * 26;
                    String o = ms.options[i];
                    boolean on = ms.has(o), oh = hover(rx + 6, oy, rw - 12, 24);
                    if (oh) R2D.rect(rx + 6, oy, rw - 12, 24, 6, 0x10ffffff);
                    R2D.rect(rx + 14, oy + 5, 14, 14, corner(4), on ? acc() : 0x24ffffff);
                    if (on) Icons.draw("check", rx + 21, oy + 12, 10, INK);
                    SettingIcons.choice(o,rx+44,oy+12,on?TEXT:TEXT2);
                    Font.MEDIUM.drawMid(Font.MEDIUM.trim(o,12,rw-72), rx + 58, oy + 12, 12, on ? TEXT : TEXT2);
                    if (expanded == s) onClick(rx + 6, oy, rw - 12, 24, () -> { ms.toggle(o); click(); });
                }
                unclip();
            }
            return total;
        }
        if (s instanceof ColorSetting c) return drawColor(c, rx, ry, rw, hv);
        if (s instanceof KeySetting k) {
            rowBg(rx, ry, rw, 34, hv);
            label(s, rx, ry + 17);
            boolean l = listening == k;
            String v = l ? "Нажмите клавишу…" : k.get() == KeySetting.NONE ? "Нет" : keyName(k.get());
            float vw = Font.MEDIUM.width(v, 12) + 18;
            R2D.rect(rx + rw - vw - 66, ry + 6, vw, 22, 6, l ? Colors.withAlpha(acc(), 60) : field());
            Font.MEDIUM.drawMidCentered(v, rx + rw - vw / 2 - 66, ry + 17, 12, TEXT);
            // hold / toggle switch
            R2D.rect(rx + rw - 60, ry + 6, 52, 22, 6, field());
            Font.MEDIUM.drawMidCentered(k.hold ? "Hold" : "Toggle", rx + rw - 34, ry + 17, 10.5f, TEXT2);
            onClick(rx, ry, rw - 62, 34, () -> { listening = l ? null : k; click(); }, () -> { k.set(KeySetting.NONE); listening = null; });
            onClick(rx + rw - 62, ry, 62, 34, () -> { k.hold = !k.hold; click(); });
            return 34;
        }
        if (s instanceof TextSetting t) {
            rowBg(rx, ry, rw, 34, hv);
            label(s, rx, ry + 17);
            boolean f = focus == t;
            float fw = Math.min(160, rw * 0.5f);
            R2D.rect(rx + rw - fw - 8, ry + 6, fw, 22, 6, field());
            if (f) R2D.outline(rx + rw - fw - 8, ry + 6, fw, 22, 6, 1, Colors.withAlpha(acc(), 160));
            String v = t.get() + (f && caret() ? "|" : "");
            Font.MEDIUM.drawMid(Font.MEDIUM.trimStart(v, 12, fw - 14), rx + rw - fw, ry + 17, 12, TEXT);
            onClick(rx, ry, rw, 34, () -> focus = t);
            return 34;
        }
        if (s instanceof ButtonSetting b) {
            boolean bh = hover(rx, ry, rw, 32);
            R2D.rect(rx, ry, rw, 32, 8, bh ? Colors.withAlpha(acc(), 70) : Colors.withAlpha(acc(), 38));
            R2D.outline(rx, ry, rw, 32, 8, 1, Colors.withAlpha(acc(), 90));
            Icons.draw(SettingIcons.setting(s),rx+18,ry+16,13,TEXT);
            Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(s.name,12.5f,rw-62), rx + rw / 2+7, ry + 16, 12.5f, TEXT);
            onClick(rx, ry, rw, 32, () -> { click(); b.run(); });
            return 32;
        }
        return 0;
    }

    private void rowBg(float rx, float ry, float rw, float rh, boolean hv) {
        R2D.rect(rx, ry, rw, rh, corner(8), hv ? 0x10ffffff : 0x08ffffff);
    }

    private void label(Setting<?> s, float rx, float cy) {
        Icons.draw(SettingIcons.setting(s),rx+18,cy,12,TEXT2);
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(s.name, 12.5f, 138), rx + 32, cy, 12.5f, 0xffe6e8ec);
    }

    // ------------------------------------------------------------------ colour picker
    private float[] hsvOf(ColorSetting c, boolean second) {
        float[] v = hsv.get(c);
        int rgb = second ? c.rgb2 : c.rgb();
        if (v == null || v[3] != (second ? 1 : 0) || Colors.hsv(v[0], v[1], v[2]) != (rgb & 0xffffff)) {
            float[] h = Colors.toHsv(rgb);
            float hue = v != null && h[1] < 0.01f ? v[0] : h[0];
            v = new float[]{hue, h[1], h[2], second ? 1 : 0};
            hsv.put(c, v);
        }
        return v;
    }

    private void applyHsv(ColorSetting c, float[] v) {
        int rgb = Colors.hsv(v[0], v[1], v[2]);
        if (editSecond && c.mode == ColorSetting.Mode.GRADIENT) c.rgb2 = rgb; else c.setRgb(rgb);
        if (c.mode == ColorSetting.Mode.CLIENT || c.mode == ColorSetting.Mode.RAINBOW) c.mode = ColorSetting.Mode.CUSTOM;
    }

    private static final int[] PRESETS = {0x3b82f6, 0x22d3ee, 0x8b5cf6, 0xec4899, 0xef4444, 0xf97316, 0xfacc15, 0x22c55e, 0x14b8a6, 0xffffff};

    private float drawColor(ColorSetting c, float rx, float ry, float rw, boolean hv) {
        float e = expandOf(c);
        float bodyH = 262;
        float total = 34 + bodyH * Anim.easeOutCubic(e);
        rowBg(rx, ry, rw, total, hv || e > 0);
        label(c, rx, ry + 17);
        // swatch
        float sx = rx + rw - 36, sy = ry + 7;
        if (c.mode == ColorSetting.Mode.RAINBOW || c.mode == ColorSetting.Mode.GRADIENT)
            R2D.rect4(sx, sy, 24, 20, 6, c.get(0f) | 0xff000000, c.get(0.33f) | 0xff000000, c.get(0.66f) | 0xff000000, c.get(0.9f) | 0xff000000);
        else R2D.rect(sx, sy, 24, 20, 6, c.get() | 0xff000000);
        R2D.outline(sx, sy, 24, 20, 6, 1, 0x30ffffff);
        String mode = switch (c.mode) { case CLIENT -> "Клиент"; case RAINBOW -> "Радуга"; case GRADIENT -> "Градиент"; default -> "Свой"; };
        Font.MEDIUM.drawMidRight(mode, sx - 8, ry + 17, 11.5f, TEXT2);
        onClick(rx, ry, rw, 34, () -> { expanded = expanded == c ? null : c; editSecond = false; click(); });
        if (e <= 0.01f) return total;
        clip(rx, ry + 34, rw, total - 34);
        boolean live = expanded == c && e > .995f && popAnim > .995f;
        float bx = rx + 10, by = ry + 38, bw = rw - 20;
        // mode tabs
        String[] names = {"Свой", "Градиент", "Радуга", "Клиент"};
        ColorSetting.Mode[] modes = {ColorSetting.Mode.CUSTOM, ColorSetting.Mode.GRADIENT, ColorSetting.Mode.RAINBOW, ColorSetting.Mode.CLIENT};
        float tw = bw / 4;
        R2D.rect(bx, by, bw, 24, 7, field());
        for (int i = 0; i < 4; i++) {
            boolean on = c.mode == modes[i];
            if (on) R2D.rect(bx + i * tw + 2, by + 2, tw - 4, 20, 4, acc());
            Font.MEDIUM.drawMidCentered(names[i], bx + i * tw + tw / 2, by + 12, 11, on ? INK : TEXT2);
            final ColorSetting.Mode md = modes[i];
            if (live) onClick(bx + i * tw, by, tw, 24, () -> { if(expanded!=c)return;c.setMode(md); editSecond = false;hsv.remove(c);ConfigManager.saveState();click(); });
        }
        by += 32;
        boolean second = editSecond && c.mode == ColorSetting.Mode.GRADIENT;
        float[] v = hsvOf(c, second);
        // SV square
        float qw = bw - 26, qh = 110;
        int hueRgb = Colors.hsv(v[0], 1, 1) | 0xff000000;
        R2D.rect4(bx, by, qw, qh, 7, 0xffffffff, hueRgb, hueRgb, 0xffffffff);
        R2D.rect4(bx, by, qw, qh, 7, 0x00000000, 0x00000000, 0xff000000, 0xff000000);
        float kx = bx + v[1] * qw, ky = by + (1 - v[2]) * qh;
        R2D.ring(kx, ky, 5.5f, 2, 0xffffffff);
        final float fby = by;
        if (live) onDrag(bx, by, qw, qh, (mx, my) -> { v[1] = clamp((mx - bx) / qw); v[2] = 1 - clamp((my - fby) / qh); applyHsv(c, v); });
        // hue bar
        float hx = bx + qw + 8, hw = 18;
        for (int i = 0; i < 6; i++) {
            int c1 = Colors.hsv(i / 6f, 1, 1) | 0xff000000, c2 = Colors.hsv((i + 1) / 6f, 1, 1) | 0xff000000;
            float r = (i == 0 || i == 5) ? 0 : 0;
            R2D.rectV(hx, by + qh * i / 6f, hw, qh / 6f + 0.6f, r, c1, c2);
        }
        R2D.outline(hx, by, hw, qh, 4, 1, 0x30ffffff);
        R2D.rect(hx - 2, by + v[0] * qh - 2, hw + 4, 4, 2, 0xffffffff);
        if (live) onDrag(hx - 2, by, hw + 4, qh, (mx, my) -> { v[0] = clamp((my - fby) / qh) * 0.999f; applyHsv(c, v); });
        by += qh + 10;
        // alpha
        Font.MEDIUM.drawMid("Прозрачность", bx, by + 6, 11, TEXT2);
        float ax = bx + 86, aw = bw - 86 - 34;
        R2D.rectH(ax, by + 3, aw, 6, 3, 0x30ffffff, c.get() | 0xff000000);
        float akx = ax + aw * c.alpha;
        R2D.circle(akx, by + 6, 5.5f, 0xffffffff);
        Font.MEDIUM.drawMidRight(Math.round(c.alpha * 100) + "%", bx + bw, by + 6, 11, TEXT);
        if (live) onDrag(ax - 4, by - 4, aw + 8, 20, (mx, my) -> c.alpha = Math.round(clamp((mx - ax) / aw) * 100) / 100f);
        by += 22;
        // rainbow / gradient speed
        Font.MEDIUM.drawMid("Скорость", bx, by + 6, 11, TEXT2);
        float spx = bx + 86, spw = bw - 86 - 34;
        R2D.rect(spx, by + 3, spw, 6, 3, 0x24ffffff);
        float sp = clamp((c.rainbowSpeed - 0.1f) / 3.9f);
        R2D.rect(spx, by + 3, Math.max(6, spw * sp), 6, 3, acc());
        R2D.circle(spx + spw * sp, by + 6, 5.5f, 0xffffffff);
        Font.MEDIUM.drawMidRight(String.format(Locale.ROOT, "%.1f", c.rainbowSpeed), bx + bw, by + 6, 11, TEXT);
        if (live) onDrag(spx - 4, by - 4, spw + 8, 20, (mx, my) -> c.rainbowSpeed = Math.round((0.1f + clamp((mx - spx) / spw) * 3.9f) * 10) / 10f);
        by += 22;
        // presets + gradient slot selector
        float pw2 = 18, pg = 5;
        for (int i = 0; i < PRESETS.length; i++) {
            float ppx = bx + i * (pw2 + pg);
            R2D.rect(ppx, by, pw2, pw2, 5, PRESETS[i] | 0xff000000);
            if ((second ? c.rgb2 : c.rgb()) == PRESETS[i] && c.mode != ColorSetting.Mode.CLIENT && c.mode != ColorSetting.Mode.RAINBOW) R2D.outline(ppx - 2, by - 2, pw2 + 4, pw2 + 4, 6, 1.5f, 0xffffffff);
            final int col = PRESETS[i];
            if (live) onClick(ppx, by, pw2, pw2, () -> { if (editSecond && c.mode == ColorSetting.Mode.GRADIENT) c.rgb2 = col; else c.setRgb(col); if (c.mode != ColorSetting.Mode.GRADIENT) c.mode = ColorSetting.Mode.CUSTOM; hsv.remove(c); click(); });
        }
        if (c.mode == ColorSetting.Mode.GRADIENT) {
            float gx = bx + bw - 44;
            for (int k = 0; k < 2; k++) {
                float sx2 = gx + k * 24;
                R2D.rect(sx2, by - 1, 20, 20, 6, (k == 0 ? c.rgb() : c.rgb2) | 0xff000000);
                if ((k == 1) == editSecond) R2D.outline(sx2 - 2, by - 3, 24, 24, 7, 1.5f, acc());
                final boolean sec = k == 1;
                if (live) onClick(sx2, by - 1, 20, 20, () -> { editSecond = sec; click(); });
            }
        }
        unclip();
        return total;
    }

    private static float clamp(float v) { return v < 0 ? 0 : Math.min(1, v); }

    // ================================================================== HUD editor
    // After Arcanic's HudEditorScreen + HudDrag (GPLv3): a faint grid, snapping to the centre lines and the edges with
    // guides, a frame per element, a grip at the corner to resize, the name above, right click toggles an element
    // (a switched-off one stays in place, dimmed), the wheel scales, and a hint pill at the bottom.
    private boolean snapX, snapY;
    private void drawHudEditor(float sw, float sh) {
        for (float gx = 0; gx < sw; gx += 40) R2D.rect(gx, 0, 1, sh, 0, 0x0affffff);
        for (float gy = 0; gy < sh; gy += 40) R2D.rect(0, gy, sw, 1, 0, 0x0affffff);
        if (draggingHud != null && snapX) { R2D.shadow(sw / 2 - .5f, 0, 1, sh, 0, 6, 0x40ffffff); R2D.rect(sw / 2 - .5f, 0, 1, sh, 0, 0xddffffff); }
        if (draggingHud != null && snapY) { R2D.shadow(0, sh / 2 - .5f, sw, 1, 0, 6, 0x40ffffff); R2D.rect(0, sh / 2 - .5f, sw, 1, 0, 0xddffffff); }
        float ratio = ThemeModule.I.hudScale() / R2D.uiScale;
        for (Module m : ModuleManager.all()) {
            if (!(m instanceof HudModule hud)) continue;
            if (m instanceof dev.montana.hud.HudStats stat && !dev.montana.hud.HudIndicators.visible(stat)) continue;
            boolean on = m.isEnabled();
            float hx = hud.fx * sw, hy = hud.fy * sh;
            float pa = R2D.alpha; R2D.alpha = pa * (on ? 1 : .35f);
            R2D.push(); R2D.scaleAt(ratio, hx, hy);
            try { hud.renderAt(true); } catch (Throwable ignored) {}
            R2D.pop();
            R2D.alpha = pa;
            float ww = Math.max(16, hud.w * hud.scale * ratio), hh = Math.max(12, hud.h * hud.scale * ratio);
            boolean hv = hover(hx, hy, ww, hh), drag = draggingHud == hud;
            float hk = hoverAnim("hud:" + m.name, hv || drag ? 1 : 0, 16);
            if (hk > .01f) R2D.shadow(hx - 3, hy - 3, ww + 6, hh + 6, corner(10), 10, Colors.withAlphaF(0xffffff, .10f * hk));
            R2D.outline(hx - 3, hy - 3, ww + 6, hh + 6, corner(10), 1, drag ? 0xffffffff : Colors.lerp(0x40ffffff, 0xd0ffffff, hk));
            // corner grip
            float gs = 13, gx = hx + ww - gs / 2, gy = hy + hh - gs / 2;
            boolean gh = hover(gx - 4, gy - 4, gs + 8, gs + 8);
            float gk = hoverAnim("grip:" + m.name, hv || gh || drag ? 1 : 0, 16), ghk = hoverAnim("griph:" + m.name, gh ? 1 : 0, 18);
            if (gk > .01f) {
                float a0 = R2D.alpha; R2D.alpha = a0 * gk;
                float s = gs + 3 * ghk, ox = gx - (s - gs) / 2, oy = gy - (s - gs) / 2;
                R2D.shadow(ox, oy + 2, s, s, s / 3, 8, 0x60000000);
                R2D.rect(ox, oy, s, s, s / 3, Colors.lerp(0xe6ffffff, 0xffffffff, ghk));
                R2D.line(ox + s * .3f, oy + s * .7f, ox + s * .7f, oy + s * .3f, 1.3f, INK);
                R2D.line(ox + s * .5f, oy + s * .7f, ox + s * .7f, oy + s * .5f, 1.3f, INK);
                R2D.alpha = a0;
            }
            if (hv || drag) {
                String lab = m.name + (on ? "" : " · выкл") + "   " + Math.round(hud.scale * 100) + "%";
                float lw = Font.SEMIBOLD.width(lab, 10.5f) + 18, lh = 21, ly = hy - lh - 8 < 0 ? hy + hh + 8 : hy - lh - 8;
                R2D.rect(hx - 3, ly, lw, lh, corner(7), 0xf0111216);
                R2D.outline(hx - 3, ly, lw, lh, corner(7), 1, hairline(30));
                Font.SEMIBOLD.drawMid(lab, hx + 6, ly + lh / 2, 10.5f, on ? TEXT : TEXT2);
            }
            addRegion(hx, hy, ww, hh, null, new BiConsumer<>() {
                float ox = Float.NaN, oy;
                public void accept(Float mx, Float my) {
                    if (Float.isNaN(ox)) { ox = mx - hx; oy = my - hy; }
                    draggingHud = hud;
                    float nx = mx - ox, ny = my - oy, snap = 8;
                    snapX = Math.abs(nx + ww / 2 - sw / 2) < snap; if (snapX) nx = sw / 2 - ww / 2;
                    snapY = Math.abs(ny + hh / 2 - sh / 2) < snap; if (snapY) ny = sh / 2 - hh / 2;
                    if (Math.abs(nx - 6) < snap) nx = 6;
                    if (Math.abs(nx + ww - (sw - 6)) < snap) nx = sw - 6 - ww;
                    if (Math.abs(ny - 6) < snap) ny = 6;
                    if (Math.abs(ny + hh - (sh - 6)) < snap) ny = sh - 6 - hh;
                    hud.fx = Math.max(0, Math.min(1 - ww / sw, nx / sw));
                    hud.fy = Math.max(0, Math.min(1 - hh / sh, ny / sh));
                }
            }, am -> hud.scale = Math.max(0.5f, Math.min(2.5f, Math.round((hud.scale + am * 0.05f) * 20) / 20f)),
               () -> { hud.toggle(); ConfigManager.saveState(); click(); }, false);
            addRegion(gx - 4, gy - 4, gs + 8, gs + 8, null, new BiConsumer<>() {
                float s0 = Float.NaN, d0;
                public void accept(Float mx, Float my) {
                    draggingHud = hud;
                    float d = (float) Math.hypot(mx - hx, my - hy);
                    if (Float.isNaN(s0)) { s0 = hud.scale; d0 = Math.max(4f, d); }
                    hud.scale = Math.max(0.5f, Math.min(2.5f, Math.round(s0 * d / d0 * 20f) / 20f));
                }
            }, null, null, false);
        }
        // hint pill with a way back for mouse users
        String hint = "ЛКМ — двигать   ·   угол или колесо — размер   ·   ПКМ — вкл/выкл   ·   Esc — назад";
        float hw = Font.MEDIUM.width(hint, 11.5f) + 40 + 74, hh = 34, hx = (sw - hw) / 2, hy = sh - hh - 24;
        R2D.shadow(hx, hy + 4, hw, hh, corner(10), 18, 0x90000000);
        R2D.rect(hx, hy, hw, hh, corner(10), 0xf0101114);
        R2D.outline(hx, hy, hw, hh, corner(10), 1, hairline(24));
        R2D.glowCircle(hx + 20, hy + hh / 2, 6, 8, 0x22ffffff);
        PixelLogo.draw(hx + 14, hy + hh / 2 - 6, 12, 0xffffffff);
        Font.MEDIUM.drawMid(hint, hx + 34, hy + hh / 2, 11.5f, TEXT2);
        float bx = hx + hw - 70, bw = 62;
        boolean bh = hover(bx, hy + 6, bw, hh - 12);
        glow(bx, hy + 6, bw, hh - 12, corner(7), bh ? 1 : 0);
        R2D.rect(bx, hy + 6, bw, hh - 12, corner(7), bh ? 0xffffffff : 0xe6ffffff);
        Font.SEMIBOLD.drawMidCentered("Готово", bx + bw / 2, hy + hh / 2, 11, INK);
        blocker(hx, hy, hw, hh);
        onClick(bx, hy + 6, bw, hh - 12, () -> { page = Page.MODULES; ConfigManager.saveState(); click(); });
    }

    // ================================================================== configs
    private void drawConfigs() {
        float cx = x + 18, cw = w - 36, cy = y + 72;
        if (!sideLayout) {
            Font.BOLD.drawMid("Конфиги", cx, cy + 6, 16, TEXT);
            Font.MEDIUM.drawMid("Сохранённые наборы модулей, настроек и HUD", cx, cy + 25, 11, TEXT2);
            cy += 42;
        }
        boolean f = "config".equals(focus);
        float sbw = 112, fw = cw - sbw - 8;
        R2D.rect(cx, cy, fw, 32, corner(9), f ? 0x1affffff : 0x24000000);
        R2D.outline(cx, cy, fw, 32, corner(9), 1, f ? Colors.withAlpha(acc(), 150) : 0x12ffffff);
        boolean empty = configName.isEmpty() && !f;
        Font.MEDIUM.drawMid(empty ? "Имя нового конфига" : Font.MEDIUM.trim(configName + (f && caret() ? "|" : ""), 12, fw - 24), cx + 12, cy + 16, 12, empty ? MUTED : TEXT);
        onClick(cx, cy, fw, 32, () -> focus = "config");
        button("Сохранить", cx + fw + 8, cy, sbw, 32, true, () -> { String name = ConfigManager.sanitize(configName); if (ConfigManager.save(name)) { ConfigManager.activateSaved(name); ConfigManager.saveState(); toast("Конфиг «" + name + "» сохранён"); } else toast("Не удалось сохранить конфиг"); });
        cy += 44;
        Font.MEDIUM.drawMid("Сохранённые", cx + 2, cy + 6, 10, MUTED);
        cy += 16;
        List<String> list = ConfigManager.list();
        float rowH = 38, top = cy, bottom = y + h - 12 - 42;
        float avail = Math.max(rowH, bottom - top);
        float listH = Math.min(avail, Math.max(rowH, list.size() * rowH));
        float max = Math.max(0, list.size() * rowH - listH);
        cfgScrollTarget = Math.max(0, Math.min(max, cfgScrollTarget));
        cfgScroll = Anim.to(cfgScroll, cfgScrollTarget, 18);
        onScroll(cx, top, cw, listH, a -> cfgScrollTarget -= a * 50);
        R2D.rect(cx, top, cw, listH, corner(10), 0x0cffffff);
        R2D.outline(cx, top, cw, listH, corner(10), 1, 0x10ffffff);
        clip(cx, top, cw, listH);
        float rowY = top - cfgScroll;
        for (int i = 0; i < list.size(); i++, rowY += rowH) {
            String n = list.get(i);
            if (rowY + rowH < top || rowY > top + listH) continue;
            boolean cur = n.equals(ConfigManager.current), hv = hover(cx, rowY, cw, rowH);
            if (hv) R2D.rect(cx, rowY, cw, rowH, 0, 0x0affffff);
            if (i > 0) R2D.rect(cx + 12, rowY, cw - 24, 1, 0, 0x10ffffff);
            float maxName = Math.max(60, cw - (hv ? 300 : 120));
            String shownName = Font.SEMIBOLD.trim(n, 12.5f, maxName);
            Font.SEMIBOLD.drawMid(shownName, cx + 16, rowY + rowH / 2, 12.5f, TEXT);
            if (cur) {
                float tw = Font.MEDIUM.width("Активный", 9.5f) + 12, tx = cx + 24 + Font.SEMIBOLD.width(shownName, 12.5f);
                R2D.rect(tx, rowY + rowH / 2 - 8, tw, 16, 5, 0x1effffff);
                Font.MEDIUM.drawMidCentered("Активный", tx + tw / 2, rowY + rowH / 2, 9.5f, TEXT);
            }
            if (hv) {
                float bx = cx + cw - 6;
                bx -= 32; iconButton("trash-2", bx, rowY + 3, () -> { if (n.equals(ConfigManager.current)) toast("Нельзя удалить активный конфиг"); else toast(ConfigManager.delete(n) ? "Удалён: " + n : "Не удалось удалить конфиг"); });
                bx -= 36; iconButton("copy", bx, rowY + 3, () -> { String exported = ConfigManager.shareCode(n); if (exported != null) { client.keyboard.setClipboard(exported); toast("Код конфига «" + n + "» скопирован — отправь его другу"); } else toast("Не удалось прочитать конфиг"); });
                bx -= 36; iconButton("save", bx, rowY + 3, () -> toast(ConfigManager.save(n) ? "Перезаписан: " + n : "Не удалось сохранить конфиг"));
                bx -= 94; button("Загрузить", bx, rowY + 5, 88, 28, false, () -> { if (ConfigManager.load(n)) { configName = n; ConfigManager.saveState(); toast("Загружен: " + n); } else toast("Не удалось загрузить конфиг"); });
            }
        }
        unclip();
        if (list.isEmpty()) Font.MEDIUM.drawMidCentered("Пока нет сохранённых конфигов", cx + cw / 2, top + rowH / 2, 12, MUTED);
        float fy = Math.min(y + h - 12 - 30, top + listH + 12);
        button("Открыть папку", cx, fy, 132, 30, false, () -> { try { java.nio.file.Files.createDirectories(ConfigManager.dir()); net.minecraft.util.Util.getOperatingSystem().open(ConfigManager.dir().toFile()); } catch (Exception e) { toast("Не удалось открыть папку"); } });
        button("Вставить код друга", cx + 140, fy, 170, 30, true, () -> { String got = ConfigManager.installCode(client.keyboard.getClipboard()); if (got != null) { configName = got; toast("Конфиг «" + got + "» установлен и включён"); } else toast("Нужен переносимый MV2-код; короткие коды требуют сервиса"); });
        if (cw > 500) button("Поделиться текущим", cx + 318, fy, 180, 30, false, () -> { String code = ConfigManager.shareCurrentCode(); if (code != null) { client.keyboard.setClipboard(code); toast("Код скопирован (" + code.length() + " симв.) — отправь другу"); } else toast("Не удалось создать код"); });
    }

    private void button(String label, float bx, float by, float bw, float bh, boolean primary, Runnable r) {
        boolean hv = hover(bx, by, bw, bh);
        glow(bx, by, bw, bh, corner(8), hv ? 1 : 0);
        if (primary) R2D.rect(bx, by, bw, bh, corner(8), hv ? 0xffffffff : 0xf0f1f3f6);
        else R2D.rect(bx, by, bw, bh, 8, hv ? 0x22ffffff : 0x14ffffff);
        Font.SEMIBOLD.drawMidCentered(label, bx + bw / 2, by + bh / 2, 12.5f, primary ? INK : TEXT);
        onClick(bx, by, bw, bh, () -> { click(); r.run(); });
    }

    private void iconButton(String icon, float bx, float by, Runnable r) {
        boolean hv = hover(bx, by, 32, 32);
        R2D.rect(bx, by, 32, 32, corner(8), hv ? 0x22ffffff : 0x10ffffff);
        Icons.draw(icon, bx + 16, by + 16, 14, hv ? TEXT : TEXT2);
        onClick(bx, by, 32, 32, () -> { click(); r.run(); });
    }

    private void toast(String s) { toast = s; toastUntil = System.currentTimeMillis() + 2200; }

    private void drawToast(float sw, float sh) {
        if (toast == null || System.currentTimeMillis() > toastUntil) return;
        float a = Math.min(1, (toastUntil - System.currentTimeMillis()) / 300f);
        float prev = R2D.alpha; R2D.alpha = prev * a;
        float tw = Font.MEDIUM.width(toast, 12.5f) + 44;
        R2D.shadow(sw / 2 - tw / 2, 20, tw, 34, 10, 12, 0x60000000);
        R2D.rect(sw / 2 - tw / 2, 20, tw, 34, corner(10), 0xf2101114);
        R2D.outline(sw / 2 - tw / 2, 20, tw, 34, corner(10), 1, hairline(24));
        Icons.draw("check", sw / 2 - tw / 2 + 18, 37, 13, acc());
        Font.MEDIUM.drawMid(toast, sw / 2 - tw / 2 + 32, 37, 12.5f, TEXT);
        R2D.alpha = prev;
    }

    private static void click() { Sounds.play("ui_click", 1); }

    public static String keyName(int key) {
        if (key == KeySetting.NONE) return "Нет";
        if (key <= -100) { int b = -100 - key; return b == 0 ? "ЛКМ" : b == 1 ? "ПКМ" : b == 2 ? "СКМ" : "Mouse " + (b + 1); }
        String n = GLFW.glfwGetKeyName(key, 0);
        if (n != null) return n.toUpperCase(Locale.ROOT);
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LShift"; case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RShift";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCtrl"; case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCtrl";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LAlt"; case GLFW.GLFW_KEY_RIGHT_ALT -> "RAlt";
            case GLFW.GLFW_KEY_SPACE -> "Space"; case GLFW.GLFW_KEY_TAB -> "Tab"; case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_ENTER -> "Enter"; case GLFW.GLFW_KEY_BACKSPACE -> "Back"; case GLFW.GLFW_KEY_DELETE -> "Del";
            case GLFW.GLFW_KEY_INSERT -> "Ins"; case GLFW.GLFW_KEY_HOME -> "Home"; case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp"; case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            case GLFW.GLFW_KEY_UP -> "↑"; case GLFW.GLFW_KEY_DOWN -> "↓"; case GLFW.GLFW_KEY_LEFT -> "←"; case GLFW.GLFW_KEY_RIGHT -> "→";
            default -> key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25 ? "F" + (key - GLFW.GLFW_KEY_F1 + 1) : "#" + key;
        };
    }

    // ================================================================== input
    private Region top(float px, float py, java.util.function.Predicate<Region> want) {
        for (int i = regions.size() - 1; i >= 0; i--) {
            Region r = regions.get(i);
            if (!r.contains(px, py)) continue;
            if (want.test(r)) return r;
            if (r.blocker) return null;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        float px = R2D.mx(mx), py = R2D.my(my);
        if (listening != null) {
            if (selected == null) { if (button > 1) listening.set(-100 - button); listening = null; if (button > 1) return true; }
            else if (button > 1 || !insidePopover(px, py)) { listening.set(-100 - button); listening = null; return true; }
        }
        if (button == 0) {
            Region r = top(px, py, q -> q.click != null || q.drag != null);
            if (!(focus instanceof TextSetting) || r == null || r.click == null) focus = r != null && r.click != null ? focus : null;
            if (r != null) {
                if (r.drag != null) { activeDrag = r.drag; r.drag.accept(px, py); }
                else {r.click.run();regions=java.util.List.of();}
            } else if (selected != null && !insidePopover(px, py) && page == Page.MODULES && !insideMain(px, py)) {
                selected = null;
            }
            return true;
        }
        if (button == 1) {
            Region r = top(px, py, q -> q.right != null);
            if (r != null) r.right.run();
            return true;
        }
        return true;
    }

    private boolean insidePopover(float px, float py) {
        for (float[] l : upperLayers) if (px >= l[0] && py >= l[1] && px < l[2] && py < l[3]) return true;
        return false;
    }
    private boolean insideMain(float px, float py) { return px >= x && py >= y && px < x + w && py < y + h; }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (activeDrag != null) activeDrag.accept(R2D.mx(mx), R2D.my(my));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (activeDrag != null) { activeDrag = null; ConfigManager.saveState(); Sounds.play("ui_slider", 1); }
        draggingHud = null; snapX = snapY = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        float px = R2D.mx(mx), py = R2D.my(my);
        Region r = top(px, py, q -> q.scroll != null);
        if (r != null) r.scroll.scroll((float) vertical);
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (Character.isISOControl(c)) return false;
        if (focus instanceof TextSetting t) { if (t.get().length() < 256) t.set(t.get() + c); }
        else if ("search".equals(focus)) { if (search.length() < 32) search += c; scrollTarget = 0; }
        else if ("config".equals(focus)) { if (configName.length() < 32 && (Character.isLetterOrDigit(c) || c == '-' || c == '_')) configName += c; }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (listening != null) {
            listening.set(key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE ? KeySetting.NONE : key);
            listening = null;
            return true;
        }
        boolean ctrl = (mods & GLFW.GLFW_MOD_CONTROL) != 0;
        if (focus != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (focus instanceof TextSetting t && !t.get().isEmpty()) t.set(ctrl ? "" : t.get().substring(0, t.get().length() - 1));
                else if ("search".equals(focus) && !search.isEmpty()) search = ctrl ? "" : search.substring(0, search.length() - 1);
                else if ("config".equals(focus) && !configName.isEmpty()) configName = ctrl ? "" : configName.substring(0, configName.length() - 1);
                return true;
            }
            if (ctrl && key == GLFW.GLFW_KEY_V) {
                String clip = client.keyboard.getClipboard().replaceAll("[\\r\\n]", "");
                if (focus instanceof TextSetting t) t.set(t.get() + clip);
                else if ("search".equals(focus)) search += clip;
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) { focus = null; return true; }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || (Montana_guiKey() == key)) {
            if (expanded != null) expanded = null;
            else if (selected != null) selected = null;
            else if (page != Page.MODULES) page = Page.MODULES;
            else close();
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_F) { focus = "search"; return true; }
        return true;
    }

    private static int Montana_guiKey() {
        try { return net.minecraft.client.util.InputUtil.fromTranslationKey(dev.montana.Montana.guiKey.getBoundKeyTranslationKey()).getCode(); }
        catch (Throwable t) { return GLFW.GLFW_KEY_RIGHT_SHIFT; }
    }

    @Override
    public void close() {
        if (closing > 0) return;
        ConfigManager.saveState();
        Sounds.play("ui_close", 1);
        closing = System.nanoTime();
    }

    @Override
    public void removed() { rememberedPage = page; rememberedCategory = category; rememberedSearch = search; rememberedScroll = scrollTarget; rememberedVisualTab=visualTab; rememberedCosmeticsTab=cosmeticsTab;MenuState.copyScroll(cosmeticsScroll,rememberedCosmeticsScroll); ConfigManager.saveState(); }
}
