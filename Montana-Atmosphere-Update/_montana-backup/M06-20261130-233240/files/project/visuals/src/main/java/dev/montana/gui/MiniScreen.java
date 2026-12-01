package dev.montana.gui;

import dev.montana.core.*;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import dev.montana.util.Sounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Small immediate-mode toolkit for Montana editor windows (sliders, toggles, cycles, buttons). */
public abstract class MiniScreen extends Screen {
    protected static final int TEXT = 0xffeef3fb, TEXT2 = 0xff9aa6b8, MUTED = 0xff5f6b7d, ACCENT_RED = 0xffd9485f;
    protected final Screen parent;
    protected float mx, my;
    protected final long opened = System.nanoTime();
    private record Hit(float x, float y, float w, float h, Runnable click, Consumer<float[]> drag) {}
    private List<Hit> hits = new ArrayList<>(), building = new ArrayList<>();
    private Hit dragging;

    protected MiniScreen(String title, Screen parent) { super(Text.literal(title)); this.parent = parent; }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int x, int y, float d) {}
    @Override protected void applyBlur() {}

    protected float uiScale(){return ThemeModule.I != null ? ThemeModule.I.menuScale.f() : 1f;}

    /** Backdrop colour drawn over the parent screen. */
    protected int dim() { return 0x9a03060c; }

    protected float openAnim() { return Anim.easeOutCubic(Math.min(1, (System.nanoTime() - opened) / 240_000_000f)); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        R2D.uiScale = uiScale();
        R2D.begin(ctx);
        building = new ArrayList<>();
        try {
            mx = R2D.mx(mouseX); my = R2D.my(mouseY);
            float a = openAnim();
            R2D.alpha = a;
            R2D.rect(0, 0, R2D.width(), R2D.height(), 0, dim());
            R2D.push();
            R2D.scaleAt(.95f + .05f * a, R2D.width() / 2, R2D.height() / 2);
            draw(R2D.width(), R2D.height());
            R2D.pop();
        } finally {
            hits = building;
            R2D.alpha = 1;
            R2D.end();
        }
    }

    protected abstract void draw(float sw, float sh);

    protected boolean hover(float x, float y, float w, float h) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    protected void click(float x, float y, float w, float h, Runnable r) { building.add(new Hit(x, y, w, h, r, null)); }
    protected void drag(float x, float y, float w, float h, Consumer<float[]> d) { building.add(new Hit(x, y, w, h, null, d)); }

    protected void window(float x, float y, float w, float h, String title, Runnable done) {
        R2D.shadow(x, y + 8, w, h, 14, 30, 0xa0000000);
        if (ThemeModule.I != null && ThemeModule.I.needsHudBlur())
            R2D.glass(x, y, w, h, 12, ThemeModule.I.panelTint(), 7, .55f);
        else R2D.rect(x, y, w, h, 12, ThemeModule.I == null ? 0xf20b111b : ThemeModule.I.panelTint());
        R2D.outline(x, y, w, h, 12, 1, ThemeModule.I == null ? 0x38ffffff : ThemeModule.I.borderColor());
        Font.BOLD.drawMid(title.toUpperCase(), x + 16, y + 20, 12.5f, TEXT);
        button("DONE", x + w - 66, y + 9, 52, 22, true, done);
    }

    protected void button(String label, float x, float y, float w, float h, boolean primary, Runnable r) {
        boolean hv = hover(x, y, w, h);
        R2D.rect(x, y, w, h, 6, primary ? Colors.withAlpha(Colors.accent(), hv ? 105 : 65) : (hv ? 0xff273345 : 0xff172131));
        R2D.outline(x, y, w, h, 6, 1, primary ? Colors.withAlpha(Colors.accent(), 190) : 0x33ffffff);
        Font.SEMIBOLD.drawMidCentered(label, x + w / 2, y + h / 2, 10.5f, TEXT);
        click(x, y, w, h, () -> { Sounds.play("ui_click", 1); r.run(); });
    }

    protected void section(String name, float x, float y, float w) {
        Font.SEMIBOLD.drawMid(name.toUpperCase(), x, y + 6, 9.5f, Colors.accent());
        R2D.rect(x + Font.SEMIBOLD.width(name.toUpperCase(), 9.5f) + 8, y + 6, w - Font.SEMIBOLD.width(name.toUpperCase(), 9.5f) - 8, 1, 0, 0x18ffffff);
    }

    /** Slider: label + value on the first line, red track below. Returns the height used. */
    protected float slider(NumberSetting s, String label, float x, float y, float w) {
        Font.MEDIUM.drawMid(label.toUpperCase(), x, y + 6, 9.5f, TEXT2);
        Font.MEDIUM.drawMidRight(s.display(), x + w, y + 6, 9.5f, TEXT2);
        float ty = y + 16, t = (float) s.norm();
        if (Float.isNaN(s.drawValue)) s.drawValue = t;
        s.drawValue = Anim.to(s.drawValue, t, 20);
        R2D.rect(x, ty, w, 3, 1.5f, 0xff2a2d36);
        R2D.rect(x, ty, w * s.drawValue, 3, 1.5f, Colors.accent());
        R2D.circle(x + w * s.drawValue, ty + 1.5f, hover(x - 4, ty - 6, w + 8, 15) ? 5f : 4.2f, 0xffffffff);
        drag(x - 4, ty - 7, w + 8, 16, p -> s.set(s.min + (s.max - s.min) * Math.max(0, Math.min(1, (p[0] - x) / w))));
        return 28;
    }

    protected float check(BoolSetting s, String label, float x, float y, float w) {
        boolean hv = hover(x, y, w, 18);
        Font.SEMIBOLD.drawMid(label.toUpperCase(), x, y + 9, 10, hv ? TEXT : 0xffd4dae4);
        float bx = x + w - 12;
        R2D.rect(bx, y + 3, 12, 12, 3, s.on() ? 0xffeef1f6 : 0xff2a2d36);
        if (s.on()) { R2D.line(bx + 2.6f, y + 9.2f, bx + 5, y + 11.6f, 1.6f, 0xff111318); R2D.line(bx + 5, y + 11.6f, bx + 9.6f, y + 6, 1.6f, 0xff111318); }
        click(x, y, w, 18, () -> { s.set(!s.on()); Sounds.play(s.on() ? Sounds.TOGGLE_ON : Sounds.TOGGLE_OFF, 1); });
        return 22;
    }

    protected float cycle(ModeSetting s, String label, float x, float y, float w) {
        Font.MEDIUM.drawMid(label.toUpperCase(), x, y + 9, 9.5f, TEXT2);
        float bw = 74, bx = x + w - bw;
        R2D.rect(bx, y + 1, bw, 16, 4, 0xff181a22);
        R2D.outline(bx, y + 1, bw, 16, 4, 1, 0x22ffffff);
        Font.MEDIUM.drawMidCentered(Font.MEDIUM.trim(s.get(), 9.5f, bw - 22), bx + bw / 2, y + 9, 9.5f, TEXT);
        Font.MEDIUM.drawMidCentered("‹", bx + 7, y + 9, 10, TEXT2);
        Font.MEDIUM.drawMidCentered("›", bx + bw - 7, y + 9, 10, TEXT2);
        click(bx, y, bw / 2, 18, () -> { s.cycle(-1); Sounds.play("ui_click", 1); });
        click(bx + bw / 2, y, bw / 2, 18, () -> { s.cycle(1); Sounds.play("ui_click", 1); });
        return 22;
    }

    protected Setting<?> find(dev.montana.core.Module m, String name) { for (Setting<?> s : m.settings) if (s.name.equals(name)) return s; return null; }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        float px = R2D.mx(x), py = R2D.my(y);
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (px >= h.x && py >= h.y && px < h.x + h.w && py < h.y + h.h) {
                if (button == 0 && h.drag != null) { dragging = h; h.drag.accept(new float[]{px, py, 1}); return true; }
                if (button == 0 && h.click != null) { h.click.run(); return true; }
            }
        }
        return onPress(px, py, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        float px = R2D.mx(x), py = R2D.my(y);
        if (dragging != null) { dragging.drag.accept(new float[]{px, py, 0}); return true; }
        return onDragged(px, py, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = null;
        onRelease(R2D.mx(x), R2D.my(y), button);
        return true;
    }

    protected boolean onPress(float x, float y, int button) { return false; }
    protected boolean onDragged(float x, float y, int button) { return false; }
    protected void onRelease(float x, float y, int button) {}

    @Override public void close() { if (client != null) client.setScreen(parent); }
}
