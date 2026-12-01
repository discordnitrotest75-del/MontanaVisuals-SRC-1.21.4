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
    static final int TEXT = 0xffeff7ff, TEXT2 = 0xffb4c7dc, MUTED = 0xff8ca4bd, LINE = 0x1effffff;
    static boolean blockStyle() { return ThemeModule.I != null && ThemeModule.I.preset.is("Minecraft"); }
    static float corner(float radius) { return blockStyle() ? Math.min(2f, radius) : radius; }
    static int bg() { return ThemeModule.I.panelTint(); }
    static int card() { return blockStyle() ? 0xff2b3328 : ThemeModule.I.preset.is("Graphite Glass") ? 0x60404d60 : ThemeModule.I.glass.on() ? 0x502a2a2a : 0xff222222; }
    static int cardHover() { return blockStyle() ? 0xff384532 : ThemeModule.I.preset.is("Graphite Glass") ? 0x8067788c : ThemeModule.I.glass.on() ? 0x78434343 : 0xff383838; }
    static int field() { return blockStyle() ? 0xff171d16 : ThemeModule.I.glass.on() ? 0x33ffffff : 0xff2b2b2b; }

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
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        R2D.uiScale = ThemeModule.I.menuScale.f();
        R2D.begin(ctx);
        building = new ArrayList<>();
        nextLayers.clear();
        try {
            mouseX = R2D.mx(mx); mouseY = R2D.my(my);
            float sw = R2D.width(), sh = R2D.height();
            float open = Anim.easeOutCubic((System.nanoTime() - opened) * ThemeModule.I.speed.f() / 260_000_000f);
            if (closing > 0) open = 1 - Anim.easeOutCubic((System.nanoTime() - closing) * ThemeModule.I.speed.f() / 160_000_000f);
            if (closing > 0 && open <= 0.01f) { super.close(); return; }
            // dimmed backdrop
            R2D.alpha = open;
            R2D.rect(0, 0, sw, sh, 0, page == Page.HUD_EDITOR ? 0x30000000 : Colors.withAlphaF(0x03060c,ThemeModule.I.dim.f()));
            if (page != Page.HUD_EDITOR && ThemeModule.I.menuSnow.on()) MenuSnow.draw(sw, sh, open);
            if (ThemeModule.I.needsHudBlur()) Blur.capture();
            w = Math.min(760, sw - 60); h = Math.min(440, sh - 120);
            sideLayout = false;
            x = (sw - w) / 2; y = (sh - h) / 2 - 22;
            R2D.push();
            R2D.scaleAt(0.94f + 0.06f * open, sw / 2, sh / 2);
            layer = 0;
            if (page == Page.HUD_EDITOR) drawHudEditor(sw, sh);
            else {
                panel(x, y, w, h, 14);
                blocker(x, y, w, h);
                boolean side = !blockStyle() && w >= 600 && h >= 330;
                sideLayout = side;
                if (!side) R2D.rectH(x + 16, y + 1, w - 32, 2, 1, Colors.withAlpha(Colors.accent(), 135), Colors.withAlpha(Colors.accent2(), 30));
                float fullX=x, fullW=w;
                if (side) { drawGlassSidebar(); x+=SIDE; w-=SIDE; drawGlassHeader(); }
                else drawHeader();
                if (page == Page.MODULES) { if (category == Category.COSMETICS && search.isBlank()) drawCosmetics(); else drawModules(); }
                else if (page == Page.THEMES) drawThemesPage();
                else drawConfigs();
                x=fullX; w=fullW;
            }
            // Sidebar layout (Involve-style) has its own navigation; the dock stays for the classic layout and the HUD editor.
            if (page == Page.HUD_EDITOR || !sideLayout) drawDock(sw, sh);
            R2D.pop();
            if (selected != null && page != Page.HUD_EDITOR) { layer = 1; drawPopover(sw, sh, open); }
            else popAnim = 0;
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
        if (blockStyle()) {
            R2D.shadow(px, py + 5, pw, ph, 0, 18, 0xa0000000);
            R2D.rect(px, py, pw, ph, 0, 0xff111610);
            R2D.rect(px + 2, py + 2, pw - 4, ph - 4, 0, bg());
            R2D.rect(px + 2, py + 2, pw - 4, 3, 0, 0xff607a4b);
            R2D.outline(px + 1, py + 1, pw - 2, ph - 2, 0, 1, ThemeModule.I.borderColor());
            return;
        }
        r = Math.min(Math.min(pw,ph)/2,r*ThemeModule.I.rounded.f());
        R2D.shadow(px, py + 6, pw, ph, r, 28, 0x80000000);
        if (ThemeModule.I.needsHudBlur()) {
            R2D.glass(px, py, pw, ph, r, bg(), 7, 0.55f);
            R2D.outline(px, py, pw, ph, r, 1, ThemeModule.I.borderColor());
        } else {
            R2D.rect(px, py, pw, ph, r, bg());
            R2D.outline(px, py, pw, ph, r, 1, ThemeModule.I.borderColor());
        }
    }

    /** Involve-style sidebar: logo, "Основное" categories, "Система" pages and the local profile at the bottom. */
    private void sideItem(String icon, String title, float iy, boolean active, Runnable r) {
        float ix = x + 10, iw = SIDE - 20, ih = 27;
        boolean hv = hover(ix, iy, iw, ih);
        if (active) { R2D.rect(ix, iy, iw, ih, corner(8), 0x1effffff); R2D.outline(ix, iy, iw, ih, corner(8), 1, 0x10ffffff); }
        else if (hv) R2D.rect(ix, iy, iw, ih, corner(8), 0x0effffff);
        int col = active ? TEXT : hv ? 0xffdde1e7 : TEXT2;
        Icons.draw(icon, ix + 15, iy + ih / 2, 12.5f, col);
        Font.SEMIBOLD.drawMid(title, ix + 30, iy + ih / 2, 11.5f, col);
        onClick(ix, iy, iw, ih, () -> { click(); r.run(); });
    }

    private void drawGlassSidebar() {
        float r = Math.min(Math.min(SIDE, h) / 2, 14 * ThemeModule.I.rounded.f());
        R2D.rect(x + 1, y + 1, SIDE - 1, h - 2, r, 0, 0, r, 0xe0080a0e);
        R2D.rect(x + SIDE, y + 14, 1, h - 28, 0, 0x16ffffff);
        PixelLogo.draw(x + 18, y + 19, 16, Colors.accent());
        Font.BOLD.drawMid("Montana", x + 41, y + 27, 14, TEXT);
        float bx = x + 46 + Font.BOLD.width("Montana", 14), bw = Font.BOLD.width("VISUALS", 7.5f) + 9;
        if (bx + bw < x + SIDE - 6) {
            R2D.rect(bx, y + 21, bw, 12, 3.5f, 0xf0ffffff);
            Font.BOLD.drawMidCentered("VISUALS", bx + bw / 2, y + 27, 7.5f, 0xff14171c);
        }
        Font.MEDIUM.drawMid("Основное", x + 16, y + 58, 9.5f, MUTED);
        float yy = y + 67;
        for (Category c : Category.values()) {
            final Category cc = c;
            sideItem(c.icon, c.title, yy, page == Page.MODULES && category == c,
                    () -> { category = cc; page = Page.MODULES; scroll = scrollTarget = 0; search = ""; selected = null; });
            yy += 30;
        }
        yy += 8;
        Font.MEDIUM.drawMid("Система", x + 16, yy + 4, 9.5f, MUTED);
        yy += 13;
        sideItem("palette", "Темы", yy, page == Page.THEMES, () -> { page = Page.THEMES; selected = null; themeScroll = themeScrollTarget = 0; });
        yy += 30;
        sideItem("save", "Конфиги", yy, page == Page.CONFIGS, () -> { page = Page.CONFIGS; selected = null; });
        yy += 30;
        sideItem("move", "Редактор HUD", yy, false, () -> { page = Page.HUD_EDITOR; selected = null; focus = null; });
        yy += 30;
        sideItem("settings", "Клиент", yy, selected == ThemeModule.I, () -> openSettings(ThemeModule.I));
        yy += 30;
        sideItem("navigation", "Telegram", yy, false, dev.montana.util.SocialLinks::openTelegram);
        yy += 30;
        float py = y + h - 50;
        if (yy < py - 10) {
            R2D.rect(x + 14, py - 6, SIDE - 28, 1, 0, 0x14ffffff);
            var mc = client;
            if (mc != null && mc.player != null) R2D.head(mc.player.getSkinTextures().texture(), x + 16, py + 5, 28, 14);
            else { R2D.circle(x + 30, py + 19, 14, 0x30ffffff); Icons.draw("user", x + 30, py + 19, 14, TEXT2); }
            String nick = mc != null && mc.getSession() != null ? mc.getSession().getUsername() : "Player";
            Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(nick, 11.5f, SIDE - 84), x + 52, py + 13, 11.5f, TEXT);
            Font.MEDIUM.drawMid("Локальный профиль", x + 52, py + 26, 9, MUTED);
            Icons.draw("chevron-up", x + SIDE - 24, py + 19, 11, TEXT2);
        }
    }

    private static String categorySubtitle(Category c) {
        return switch (c) {
            case VISUALS -> "Мир, погода, частицы и эффекты";
            case HUD -> "Элементы интерфейса поверх игры";
            case UTILITIES -> "Полезные функции и настройки клиента";
            case COSMETICS -> "Новогодние аксессуары, крылья и шапки";
            default -> "";
        };
    }

    private void drawGlassHeader() {
        String title, sub, icon;
        if (page == Page.CONFIGS) { title = "Конфиги"; sub = "Сохранённые наборы модулей, настроек и HUD"; icon = "save"; }
        else if (page == Page.THEMES) { title = "Темы"; sub = "Цвета интерфейса. Изменения применяются сразу"; icon = "palette"; }
        else { title = category.title; sub = categorySubtitle(category); icon = category.icon; }
        Icons.draw(icon, x + 27, y + 27, 15, TEXT);
        Font.BOLD.drawMid(title, x + 43, y + 27, 15, TEXT);
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(sub, 10.5f, w - 40), x + 20, y + 47, 10.5f, TEXT2);
        if (page == Page.MODULES) {
            float sw2 = 180, sx = x + w - sw2 - 16, sy = y + 14;
            boolean focused = "search".equals(focus);
            R2D.rect(sx, sy, sw2, 28, corner(8), focused ? 0x1effffff : 0x10ffffff);
            R2D.outline(sx, sy, sw2, 28, corner(8), 1, focused ? Colors.withAlpha(Colors.accent(), 150) : 0x12ffffff);
            Icons.draw("search", sx + 15, sy + 14, 12.5f, TEXT2);
            String shown = search.isEmpty() && !focused ? "Поиск модулей" : search + (focused && caret() ? "|" : "");
            Font.MEDIUM.drawMid(Font.MEDIUM.trim(shown, 12, sw2 - 36), sx + 28, sy + 14, 12, search.isEmpty() && !focused ? MUTED : TEXT);
            onClick(sx, sy, sw2, 28, () -> { focus = "search"; page = Page.MODULES; });
        }
        R2D.rect(x + 18, y + 62, w - 36, 1, 0, LINE);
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
        PixelLogo.draw(x + 20, cy - 9, 18, Colors.accent());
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
            if (blockStyle()) R2D.rect(tabAnim, y + 46, activeW, 3, 0, Colors.accent());
            else R2D.rectH(tabAnim, y + 47, activeW, 2.2f, 1.1f, Colors.accent(), Colors.accent2());
        }
        // search
        float sx = x + w - 250, sy = y + 15;
        boolean f = "search".equals(focus);
        R2D.rect(sx, sy, 160, 30, corner(8), f ? cardHover() : field());
        if (f) R2D.outline(sx, sy, 160, 30, corner(8), 1, Colors.withAlpha(Colors.accent(), 150));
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
        else R2D.circle(x + w - 32, sy + 15, 14, 0xff26364c);
        R2D.circle(x + w - 21, sy + 26, 4.2f, 0xff0b111b);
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
        String[] labels={"Все","PvP","Мир","Персонаж","Интерфейс"};float tx=x+18,ty=y+68;
        for(int i=0;i<labels.length;i++){final int index=i;float tw=Font.SEMIBOLD.width(labels[i],11)+22;boolean selected=visualTab==i;
            int tabColor = blockStyle() ? (selected ? 0xff3b5032 : hover(tx,ty,tw,24) ? cardHover() : field()) : (selected ? 0x66525d70 : hover(tx,ty,tw,24) ? cardHover() : field());
            R2D.rect(tx,ty,tw,24,corner(7),tabColor);
            Font.SEMIBOLD.drawMidCentered(labels[i],tx+tw/2,ty+12,11,selected?TEXT:TEXT2);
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
        float tx=left;for(int j=0;j<tabs.length;j++){final int tab=j;float tw=Font.MEDIUM.width(tabs[j],11)+16;R2D.rect(tx,top+42,tw,22,corner(7),cosmeticsTab==j?(blockStyle()?0xff3b5032:Colors.withAlpha(Colors.accent(),80)):field());Font.MEDIUM.drawMid(tabs[j],tx+8,top+53,11,TEXT);onClick(tx,top+42,tw,22,()->{cosmeticsTab=tab;click();});tx+=tw+5;}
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
            R2D.rect(cx,yy,cw,ch,corner(10),hv?cardHover():card());if(active)R2D.outline(cx,yy,cw,ch,corner(10),1.5f,Colors.accent());
            String icon= i==0?"x":cosmeticsTab==1?"crown":cosmeticsTab==2?"glasses":cosmeticsTab==3?"backpack":cosmeticsTab==5?"sparkles":cosmeticsTab==4?"sword":"shirt";
            if(!SettingIcons.cosmetic(cosmeticsTab,choice,cx+cw/2,yy+24)) Icons.draw(icon,cx+cw/2,yy+24,23,active?Colors.accent():TEXT2);
            Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(choice,11,cw-10),cx+cw/2,yy+54,11,TEXT);
            Font.MEDIUM.drawMidCentered(active?"Выбрано":"Выбрать",cx+cw/2,yy+74,10,active?Colors.accent():MUTED);
            onClick(cx,Math.max(yy,cy),cw,Math.max(0,Math.min(yy+ch,areaBottom)-Math.max(yy,cy)),()->{if(cosmeticsTab==5){dev.montana.modules.Emotes.choose(choice);}else if(cosmeticsTab==4){if(choiceIndex==0)dev.montana.modules.KnifeSkinsModule.unequip();else dev.montana.modules.KnifeSkinsModule.equipModel(choiceIndex-1);}else if(cosmeticsTab==0)cosmetics.choose(choice);else cosmetics.chooseSlot(cosmeticsTab,choice);click();});
        }
        unclip();
        float by=y+h-39;R2D.rect(left,by,188,28,8,hover(left,by,188,28)?cardHover():field());
        Icons.draw("sliders-horizontal",left+16,by+14,14,TEXT2);Font.SEMIBOLD.drawMid(cosmeticsTab==5?"Настройки танцев":cosmeticsTab==4?"Настройки ножей":"Настройки косметики",left+31,by+14,11.5f,TEXT);
        onClick(left,by,188,28,()->openSettings(cosmeticsTab==5?dev.montana.modules.Emotes.I:cosmeticsTab==4?dev.montana.modules.KnifeSkinsModule.I:cosmetics));
        if(cosmeticsTab==4){
            float hx=left+201,hw=Math.min(154,Math.max(42,w-237));boolean hands=dev.montana.modules.KnifeSkinsModule.handsEnabled();
            R2D.rect(hx,by,hw,28,corner(7),hover(hx,by,hw,28)?cardHover():field());
            Icons.draw(hands?"circle-dot":"circle",hx+12,by+14,9,hands?Colors.accent():MUTED);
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
        boolean showTabs=category==Category.VISUALS&&search.isBlank();if(showTabs)drawVisualTabs();
        float top = y + (showTabs?102:70), bottom = y + h - 12, left = x + 18, gap = 10, cw = (w - 36 - gap) / 2, ch = 44, rowH = ch + 8;
        float content = ((list.size() + 1) / 2) * rowH;
        float max = Math.max(0, content - (bottom - top));
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scroll = Anim.to(scroll, scrollTarget, 18);
        onScroll(x, top, w, bottom - top, a -> scrollTarget -= a * 60);
        clip(x + 6, top, w - 12, bottom - top);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            float cx = left + (i % 2) * (cw + gap), cy = top + (i / 2) * rowH - scroll;
            if (cy > bottom || cy + ch < top) continue;
            boolean hv = hover(cx, cy, cw, ch);
            float ha = hoverAnim.getOrDefault(m, 0f);
            ha = Anim.to(ha, hv ? 1 : 0, 14);
            hoverAnim.put(m, ha);
            m.toggleAnim = Anim.to(m.toggleAnim, m.isEnabled() ? 1 : 0, 14);
            boolean sel = m == selected;
            R2D.rect(cx, cy, cw, ch, corner(9), Colors.lerp(card(), cardHover(), Math.max(ha, sel ? 1 : 0)));
            if (sel || ha > .01f) R2D.outline(cx, cy, cw, ch, corner(9), 1, Colors.withAlpha(Colors.accent(), (int)(sel ? 120 : 45*ha)));
            if (m.toggleAnim > 0.01f) R2D.rectH(cx, cy + 12, 2.5f, ch - 24, 1.2f, Colors.mulAlpha(Colors.accent(), m.toggleAnim), Colors.mulAlpha(Colors.accent2(), m.toggleAnim));
            Icons.draw(m.icon, cx + 22 + ha*2, cy + ch / 2, 15, Colors.lerp(MUTED, Colors.accent(), Math.max(m.toggleAnim,ha*.5f)));
            Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(m.name, 13.5f, cw - 130), cx + 40 + ha*2, cy + ch / 2, 13.5f, Colors.lerp(0xff8792a3, TEXT, Math.max(m.toggleAnim, ha * 0.6f)));
            // bind chip
            if (m.bind.get() != KeySetting.NONE) {
                String k = keyName(m.bind.get());
                float kw = Font.MEDIUM.width(k, 10) + 10;
                R2D.rect(cx + cw - 104 - kw, cy + ch / 2 - 8, kw, 16, 5, 0x14ffffff);
                Font.MEDIUM.drawMidCentered(k, cx + cw - 104 - kw / 2, cy + ch / 2, 10, TEXT2);
            }
            boolean dh = hover(cx + cw - 92, cy + 6, 32, ch - 12);
            if (dh) R2D.rect(cx + cw - 90, cy + 11, 28, ch - 22, 7, 0x16ffffff);
            if (m.hasSettings()) Icons.draw("ellipsis", cx + cw - 76, cy + ch / 2, 16, dh || sel ? TEXT : TEXT2);
            else Font.MEDIUM.drawMidCentered(listening == m.bind ? "..." : "BIND", cx + cw - 76, cy + ch / 2, 9, dh || listening == m.bind ? TEXT : TEXT2);
            toggle(cx + cw - 50, cy + ch / 2 - 9, m.toggleAnim);
            final Module mm = m;
            onClick(cx, cy, cw - 94, ch, () -> { mm.toggle(); }, () -> { if (mm.hasSettings()) openSettings(mm); });
            if (mm.hasSettings()) onClick(cx + cw - 94, cy, 36, ch, () -> openSettings(mm), () -> openSettings(mm));
            else onClick(cx + cw - 94, cy, 36, ch, () -> { click(); selected = null; listening = listening == mm.bind ? null : mm.bind; }, () -> { mm.bind.set(KeySetting.NONE); listening = null; });
            onClick(cx + cw - 58, cy, 58, ch, mm::toggle, () -> openSettings(mm));
        }
        unclip();
        if (list.isEmpty()) Font.MEDIUM.drawMidCentered("Ничего не найдено", x + w / 2, top + 60, 14, MUTED);
        if (max > 0) {
            float trackH = bottom - top, bh = Math.max(30, trackH * (bottom - top) / content), by = top + (trackH - bh) * (scroll / max);
            R2D.rect(x + w - 9, by, 3, bh, 1.5f, 0x26ffffff);
        }
    }

    static void toggle(float tx, float ty, float t) {
        if (blockStyle()) {
            R2D.rect(tx, ty, 34, 18, 1, Colors.lerp(0xff40463d, 0xff5b963f, t));
            float knobX = tx + 3 + 16 * t;
            R2D.rect(knobX, ty + 3, 12, 12, 0, 0xffedf4e8);
            return;
        }
        int bgc = Colors.lerp(0xff2a3343, Colors.accent(), t);
        R2D.rect(tx, ty, 34, 18, 9, bgc);
        if (t > 0.01f) R2D.shadow(tx, ty, 34, 18, 9, 7, Colors.withAlpha(Colors.accent(), (int) (70 * t)));
        R2D.circle(tx + 9 + 16 * t, ty + 9, 6.5f, 0xffffffff);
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
            if (active) { R2D.shadow(bx, by, bw, bw, 9, 9, Colors.withAlpha(Colors.accent(), 90)); R2D.rectH(bx, by, bw, bw, 9, Colors.accent(), Colors.accent2()); }
            else if (hv) R2D.rect(bx, by, bw, bw, 9, 0x18ffffff);
            Icons.draw(icons[i], bx + bw / 2, by + bw / 2, 17, active ? 0xffffffff : hv ? TEXT : TEXT2);
            if (hv) {
                float tw = Font.MEDIUM.width(tips[i], 11) + 16;
                R2D.rect(bx + bw / 2 - tw / 2, dy - 30, tw, 22, 6, 0xf0101722);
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

    private float popW() { return 310; }

    private void drawPopover(float sw, float sh, float open) {
        Module m = selected;
        float pw = popW();
        popAnim = Anim.to(popAnim, 1, 16);
        // place next to the main panel (like Pulse): right side if there is room, else left, else over the panel
        if (Float.isNaN(popX)) {
            if (x + w + 14 + pw < sw - 6) popX = x + w + 14;
            else if (x - 14 - pw > 6) popX = x - 14 - pw;
            else popX = x + w - pw - 12;
            popY = y;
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
        R2D.translate(0, (1 - a) * 10);
        panel(px, py, pw, ph, 13);
        layerRect(px, py, pw, ph);
        blocker(px, py, pw, ph);
        // header (drag to move)
        onDrag(px, py, pw - 80, headH - 6, new BiConsumer<>() {
            float ox = Float.NaN, oy;
            public void accept(Float mx, Float my) { if (Float.isNaN(ox)) { ox = mx - popX; oy = my - popY; } popX = mx - ox; popY = my - oy; }
        });
        Icons.draw(m.icon, px + 24, py + 24, 16, Colors.accent());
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
            R2D.rect(cx, cy, cardW, cardH, 7, active ? 0x643a4658 : card());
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
             R2D.rect(xx,ry+29,bw,26,5,on?Colors.withAlpha(Colors.accent(),75):field());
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
            R2D.rect(tx, ty - 2, tw, 4, 2, 0xff263042);
            R2D.rectH(tx, ty - 2, Math.max(4, tw * n.drawValue), 4, 2, Colors.accent(), Colors.accent2());
            float kx = tx + tw * n.drawValue;
            R2D.shadow(kx - 6, ty - 6, 12, 12, 6, 6, Colors.withAlpha(Colors.accent(), 120));
            R2D.circle(kx, ty, 6, 0xffffffff);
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
            Font.MEDIUM.drawMidRight(current,rx+rw-30,ry+17,11,Colors.accent2());
            Icons.draw("chevron-down",rx+rw-16,ry+17,12,TEXT2);
            onClick(rx,ry,rw,34,()->{if(expanded!=s)choicePages.put(md,md.index()/6);expanded=expanded==s?null:s;click();});
            if(e>.01f){clip(rx,ry+34,rw,total-34);float cellW=(rw-20)/2;
             for(int j=0;j<amount;j++){final int idx=start+j;float xx=rx+6+(j%2)*(cellW+8),yy=ry+38+(j/2)*32;boolean on=md.index()==idx;
              R2D.rect(xx,yy,cellW,27,6,on?Colors.withAlpha(Colors.accent(),50):field());
              if(on)R2D.outline(xx,yy,cellW,27,6,1,Colors.withAlpha(Colors.accent(),130));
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
                    R2D.rect(rx + 14, oy + 5, 14, 14, 4, on ? Colors.accent() : 0xff2a3343);
                    if (on) Icons.draw("check", rx + 21, oy + 12, 10, 0xffffffff);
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
            R2D.rect(rx + rw - vw - 66, ry + 6, vw, 22, 6, l ? Colors.withAlpha(Colors.accent(), 60) : field());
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
            if (f) R2D.outline(rx + rw - fw - 8, ry + 6, fw, 22, 6, 1, Colors.withAlpha(Colors.accent(), 160));
            String v = t.get() + (f && caret() ? "|" : "");
            Font.MEDIUM.drawMid(Font.MEDIUM.trimStart(v, 12, fw - 14), rx + rw - fw, ry + 17, 12, TEXT);
            onClick(rx, ry, rw, 34, () -> focus = t);
            return 34;
        }
        if (s instanceof ButtonSetting b) {
            boolean bh = hover(rx, ry, rw, 32);
            R2D.rect(rx, ry, rw, 32, 8, bh ? Colors.withAlpha(Colors.accent(), 70) : Colors.withAlpha(Colors.accent(), 38));
            R2D.outline(rx, ry, rw, 32, 8, 1, Colors.withAlpha(Colors.accent(), 90));
            Icons.draw(SettingIcons.setting(s),rx+18,ry+16,13,TEXT);
            Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(s.name,12.5f,rw-62), rx + rw / 2+7, ry + 16, 12.5f, TEXT);
            onClick(rx, ry, rw, 32, () -> { click(); b.run(); });
            return 32;
        }
        return 0;
    }

    private void rowBg(float rx, float ry, float rw, float rh, boolean hv) {
        R2D.rect(rx, ry, rw, rh, 8, hv ? 0x0effffff : 0x07ffffff);
    }

    private void label(Setting<?> s, float rx, float cy) {
        Icons.draw(SettingIcons.setting(s),rx+18,cy,12,0xffbac5d6);
        Font.MEDIUM.drawMid(Font.MEDIUM.trim(s.name, 12.5f, 138), rx + 32, cy, 12.5f, 0xffd5dde9);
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
            if (on) R2D.rectH(bx + i * tw + 2, by + 2, tw - 4, 20, 6, Colors.accent(), Colors.accent2());
            Font.MEDIUM.drawMidCentered(names[i], bx + i * tw + tw / 2, by + 12, 11, on ? 0xffffffff : TEXT2);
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
        R2D.rect(spx, by + 3, spw, 6, 3, 0xff263042);
        float sp = clamp((c.rainbowSpeed - 0.1f) / 3.9f);
        R2D.rectH(spx, by + 3, Math.max(6, spw * sp), 6, 3, Colors.accent(), Colors.accent2());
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
                if ((k == 1) == editSecond) R2D.outline(sx2 - 2, by - 3, 24, 24, 7, 1.5f, Colors.accent());
                final boolean sec = k == 1;
                if (live) onClick(sx2, by - 1, 20, 20, () -> { editSecond = sec; click(); });
            }
        }
        unclip();
        return total;
    }

    private static float clamp(float v) { return v < 0 ? 0 : Math.min(1, v); }

    // ================================================================== HUD editor
    private void drawHudEditor(float sw, float sh) {
        R2D.rect(sw / 2 - 0.5f, 0, 1, sh, 0, 0x22ffffff);
        R2D.rect(0, sh / 2 - 0.5f, sw, 1, 0, 0x22ffffff);
        String hint = "Перетаскивайте элементы  •  угол или колесо — размер  •  ПКМ — настройки  •  Esc — назад";
        float hw = Font.MEDIUM.width(hint, 12) + 30;
        R2D.rect(sw / 2 - hw / 2, 18, hw, 30, 9, 0xd00b111b);
        Font.MEDIUM.drawMidCentered(hint, sw / 2, 33, 12, TEXT);
        for (Module m : ModuleManager.all()) {
            if (!(m instanceof HudModule hud) || !m.isEnabled() || (m instanceof dev.montana.hud.HudStats stat && !dev.montana.hud.HudIndicators.visible(stat))) continue;
            float ratio = ThemeModule.I.hudScale() / ThemeModule.I.menuScale.f();
            float hx = hud.fx * sw, hy = hud.fy * sh;
            R2D.push(); R2D.scaleAt(ratio, hx, hy); hud.renderAt(true); R2D.pop();
            float ww = hud.w * hud.scale * ratio, hh = hud.h * hud.scale * ratio;
            boolean hv = hover(hx, hy, ww, hh) || draggingHud == hud;
            R2D.outline(hx - 2, hy - 2, ww + 4, hh + 4, 9, 1, hv ? Colors.accent() : 0x55ffffff);
            if (hv) {
                String lab = m.name + "  " + Math.round(hud.scale * 100) + "%";
                Font.MEDIUM.drawMid(lab, hx, hy - 10, 10.5f, TEXT);
            }
            addRegion(hx, hy, ww, hh, null, new BiConsumer<>() {
                float ox = Float.NaN, oy;
                public void accept(Float mx, Float my) {
                    if (Float.isNaN(ox)) { ox = mx - hx; oy = my - hy; }
                    draggingHud = hud;
                    float nx = mx - ox, ny = my - oy;
                    // snap to the screen centre and edges
                    if (Math.abs(nx + ww / 2 - sw / 2) < 6) nx = sw / 2 - ww / 2;
                    if (Math.abs(ny + hh / 2 - sh / 2) < 6) ny = sh / 2 - hh / 2;
                    if (Math.abs(nx - 8) < 6) nx = 8;
                    if (Math.abs(nx + ww - (sw - 8)) < 6) nx = sw - 8 - ww;
                    if (Math.abs(ny - 8) < 6) ny = 8;
                    hud.fx = Math.max(0, Math.min(1 - ww / sw, nx / sw));
                    hud.fy = Math.max(0, Math.min(1 - hh / sh, ny / sh));
                }
            }, am -> hud.scale = Math.max(0.5f, Math.min(2.5f, hud.scale + am * 0.05f)), () -> { page = Page.MODULES; openSettings(hud instanceof dev.montana.hud.HudStats ? ModuleManager.get(dev.montana.hud.HudIndicators.class) : hud); }, false);
            // resize handle in the bottom-right corner: drag to scale
            float gx = hx + ww - 4, gy = hy + hh - 4;
            boolean gh = hover(gx - 3, gy - 3, 14, 14);
            if (hv || gh) { R2D.rect(gx, gy, 8, 8, 2.5f, gh ? Colors.accent() : 0xccffffff); R2D.rect(gx + 2, gy + 2, 4, 4, 1.5f, 0xff0b111b); }
            addRegion(gx - 3, gy - 3, 14, 14, null, new BiConsumer<>() {
                float s0 = Float.NaN, d0;
                public void accept(Float mx, Float my) {
                    draggingHud = hud;
                    float d = (float) Math.hypot(mx - hx, my - hy);
                    if (Float.isNaN(s0)) { s0 = hud.scale; d0 = Math.max(4f, d); }
                    float ns = Math.round(s0 * d / d0 * 20f) / 20f;
                    hud.scale = Math.max(0.5f, Math.min(2.5f, ns));
                }
            }, null, null, false);
        }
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
        R2D.outline(cx, cy, fw, 32, corner(9), 1, f ? Colors.withAlpha(Colors.accent(), 150) : 0x12ffffff);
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
        if (primary) R2D.rectH(bx, by, bw, bh, 8, hv ? Colors.brighten(Colors.accent(), 1.12f) : Colors.accent(), Colors.accent2());
        else R2D.rect(bx, by, bw, bh, 8, hv ? 0x22ffffff : 0x14ffffff);
        Font.SEMIBOLD.drawMidCentered(label, bx + bw / 2, by + bh / 2, 12.5f, 0xffffffff);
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
        R2D.rect(sw / 2 - tw / 2, 20, tw, 34, 10, 0xf20f1724);
        Icons.draw("check", sw / 2 - tw / 2 + 18, 37, 13, Colors.accent());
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
        draggingHud = null;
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
