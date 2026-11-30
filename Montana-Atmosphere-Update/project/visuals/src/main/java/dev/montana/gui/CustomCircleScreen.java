package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.core.*;
import dev.montana.fx.CustomCircle;
import dev.montana.modules.VisualEffects;
import dev.montana.render.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import org.lwjgl.glfw.GLFW;

/** Paint your own jump circle: brush / erase / smooth on a 128 px canvas, live animated preview. */
public final class CustomCircleScreen extends MiniScreen {
    private static final NumberSetting BRUSH = new NumberSetting("Brush size", 2, 40, 1, 10).suffix(" px");
    private static final NumberSetting STRENGTH = new NumberSetting("Strength", .05, 1, .05, .6);
    private static final NumberSetting HUE = new NumberSetting("Hue", 0, 1, .01, .58);
    private static int brushColor = 0xff22d3ee;
    private static final int[] PALETTE = {0xffffffff, 0xfffb7185, 0xfff43f5e, 0xfff59e0b, 0xfffacc15, 0xff4ade80, 0xff22d3ee, 0xff3b82f6, 0xff8b5cf6, 0xffd946ef, 0xff111827};
    private enum Tool { PAINT, ERASE, SMOOTH }
    private Tool tool = Tool.PAINT;
    private final VisualEffects.JumpCircles module;
    private boolean playing = true, locked, painting;
    private float lastX = Float.NaN, lastY;
    private float cx, cy, cs; // canvas square
    private float scroll;
    private final long start = System.currentTimeMillis();

    public CustomCircleScreen(Screen parent, VisualEffects.JumpCircles module) {
        super("Custom Circle", parent);
        this.module = module;
        module.onRender3D(0); // make sure saved painting is loaded
        CustomCircle.ensureDefault();
    }

    @Override
    protected void draw(float sw, float sh) {
        float w = Math.min(640, sw - 40), h = Math.min(380, sh - 40), x = (sw - w) / 2, y = (sh - h) / 2;
        window(x, y, w, h, "Custom Circle", this::close);
        // ---------------------------------------------------------------- canvas
        float lx = x + 12, ly = y + 40, lw = w * .6f, lh = h - 52;
        R2D.rect(lx, ly, lw, lh, 9, 0xff0a0c12);
        R2D.outline(lx, ly, lw, lh, 9, 1, 0x14ffffff);
        float bx = lx + 8, by = ly + 8;
        for (Tool t : Tool.values()) {
            String n = t == Tool.PAINT ? "PAINT" : t == Tool.ERASE ? "ERASE" : "SMOOTH";
            float bw = Font.SEMIBOLD.width(n, 9.5f) + 16;
            boolean on = tool == t, hv = hover(bx, by, bw, 18);
            R2D.rect(bx, by, bw, 18, 5, on ? Colors.withAlpha(Colors.accent(), 75) : hv ? 0xff1d2028 : 0xff15171e);
            R2D.outline(bx, by, bw, 18, 5, 1, on ? Colors.withAlpha(Colors.accent(), 190) : 0x1effffff);
            Font.SEMIBOLD.drawMidCentered(n, bx + bw / 2, by + 9, 9.5f, on ? TEXT : TEXT2);
            final Tool tt = t;
            click(bx, by, bw, 18, () -> tool = tt);
            bx += bw + 5;
        }
        for (String n : new String[]{"MIRROR", "CLEAR", "RESET"}) {
            float bw = Font.SEMIBOLD.width(n, 9.5f) + 16;
            boolean hv = hover(bx, by, bw, 18);
            R2D.rect(bx, by, bw, 18, 5, hv ? 0xff1d2028 : 0xff15171e);
            R2D.outline(bx, by, bw, 18, 5, 1, 0x1effffff);
            Font.SEMIBOLD.drawMidCentered(n, bx + bw / 2, by + 9, 9.5f, TEXT2);
            click(bx, by, bw, 18, () -> { CustomCircle.pushUndo(); switch (n) { case "MIRROR" -> CustomCircle.mirror(); case "CLEAR" -> CustomCircle.clear(); default -> CustomCircle.defaultRing(); } module.savePainting(); });
            bx += bw + 5;
        }
        // lock (prevents accidental painting while previewing)
        float lockX = lx + lw - 26;
        R2D.rect(lockX, by, 18, 18, 5, locked ? Colors.withAlpha(Colors.accent(), 75) : 0xff15171e);
        R2D.outline(lockX, by, 18, 18, 5, 1, locked ? Colors.withAlpha(Colors.accent(), 190) : 0x1effffff);
        Icons.draw("lock", lockX + 9, by + 9, 10, locked ? Colors.accent() : TEXT2);
        Font.MEDIUM.drawMidRight(locked ? "LOCKED" : "EDIT", lockX - 6, by + 9, 9, TEXT2);
        click(lockX, by, 18, 18, () -> locked = !locked);

        cs = Math.min(lw - 30, lh - 64);
        cx = lx + (lw - cs) / 2; cy = ly + 34 + (lh - 64 - cs) / 2;
        // checker-free dark grid
        for (int i = 1; i < 8; i++) {
            R2D.rect(cx + cs * i / 8f, cy, .6f, cs, 0, 0x0affffff);
            R2D.rect(cx, cy + cs * i / 8f, cs, .6f, 0, 0x0affffff);
        }
        // animated preview of the painted circle (scale / fade / spin from the module settings)
        float scale = 1, alpha = 1, rot = 0;
        if (playing) {
            NumberSetting dur = (NumberSetting) find(module, "Длительность"), spin = (NumberSetting) find(module, "Вращение");
            float period = (float) (dur.d() * 1000 + 350);
            float t = Math.min(1, ((System.currentTimeMillis() - start) % (long) period) / (float) (dur.d() * 1000));
            float[] cv = module.curve(t, Montana.time());
            scale = cv[0]; alpha = cv[1]; rot = (float) Math.toDegrees(Math.toRadians(spin.d()) * t * dur.d() + cv[2]);
            if (painting) { scale = 1; alpha = 1; rot = 0; }
        }
        NumberSetting op = (NumberSetting) find(module, "Прозрачность");
        alpha *= op.f();
        R2D.push();
        R2D.rotateAt(rot, cx + cs / 2, cy + cs / 2);
        R2D.scaleAt(scale, cx + cs / 2, cy + cs / 2);
        BoolSetting glow = (BoolSetting) find(module, "Свечение");
        NumberSetting gs = (NumberSetting) find(module, "Размер свечения"), gstr = (NumberSetting) find(module, "Сила свечения");
        var id = CustomCircle.texture();
        R2D.flushVanilla();
        if (glow.on()) {
            for (int i = 3; i >= 1; i--) {
                float grow = cs * (.025f + .04f * gs.f()) * i;
                int a = (int) (255 * alpha * gstr.f() * .22f / i);
                R2D.ctx.drawTexture(RenderLayer::getGuiTextured, id, (int) (cx - grow), (int) (cy - grow), 0, 0, (int) (cs + grow * 2), (int) (cs + grow * 2), (int) (cs + grow * 2), (int) (cs + grow * 2), a << 24 | 0xffffff);
            }
        }
        R2D.ctx.drawTexture(RenderLayer::getGuiTextured, id, (int) cx, (int) cy, 0, 0, (int) cs, (int) cs, (int) cs, (int) cs, (int) (255 * alpha) << 24 | 0xffffff);
        R2D.ctx.draw();
        R2D.pop();
        // brush cursor
        if (!locked && hover(cx, cy, cs, cs)) {
            float r = BRUSH.f() * cs / CustomCircle.SIZE;
            R2D.ring(mx, my, r, 1, tool == Tool.ERASE ? 0xccff6b6b : 0xcc9fd8ff);
        }
        // play / hint
        float pbx = lx + 8, pby = ly + lh - 26;
        R2D.rect(pbx, pby, 18, 18, 5, playing ? 0xff12301e : 0xff15171e);
        R2D.outline(pbx, pby, 18, 18, 5, 1, playing ? 0xcc4ade80 : 0x22ffffff);
        Icons.draw(playing ? "pause" : "play", pbx + 9, pby + 9, 9, playing ? 0xff4ade80 : TEXT2);
        click(pbx, pby, 18, 18, () -> playing = !playing);
        Font.MEDIUM.drawMidCentered(locked ? "LOCKED" : "DRAG - " + tool.name(), lx + lw / 2, ly + lh - 17, 9.5f, MUTED);

        // ---------------------------------------------------------------- settings column
        float rx = lx + lw + 14, rw = x + w - 14 - rx, top = y + 40, bottom = y + h - 12;
        R2D.pushScissor(rx - 4, top, rw + 8, bottom - top);
        float yy = top - scroll;
        yy += slider(op, "Alpha", rx, yy, rw);
        yy += slider((NumberSetting) find(module, "Радиус"), "Size", rx, yy, rw);
        section("Animation", rx, yy, rw); yy += 16;
        yy += cycle((ModeSetting) find(module, "Тип анимации"), "Type", rx, yy, rw);
        yy += slider((NumberSetting) find(module, "Скорость"), "Speed", rx, yy, rw);
        yy += slider((NumberSetting) find(module, "Длительность"), "Lifetime", rx, yy, rw);
        yy += slider((NumberSetting) find(module, "Вращение"), "Spin", rx, yy, rw);
        section("Glow", rx, yy, rw); yy += 16;
        yy += check(glow, "Glow", rx, yy, rw);
        yy += slider(gs, "Glow size", rx, yy, rw);
        yy += slider(gstr, "Glow strength", rx, yy, rw);
        section("Brush", rx, yy, rw); yy += 16;
        yy += slider(BRUSH, "Brush size", rx, yy, rw);
        yy += slider(STRENGTH, "Strength", rx, yy, rw);
        Font.MEDIUM.drawMid("BRUSH COLOR", rx, yy + 6, 9.5f, TEXT2);
        R2D.rect(rx + rw - 22, yy, 22, 12, 3, brushColor);
        yy += 18;
        float sw2 = (rw - (PALETTE.length - 1) * 3) / PALETTE.length;
        for (int i = 0; i < PALETTE.length; i++) {
            float sx = rx + i * (sw2 + 3);
            R2D.rect(sx, yy, sw2, 12, 3, PALETTE[i]);
            if (PALETTE[i] == brushColor) R2D.outline(sx - 1, yy - 1, sw2 + 2, 14, 3.5f, 1, 0xffffffff);
            final int c = PALETTE[i];
            click(sx, yy, sw2, 12, () -> brushColor = c);
        }
        yy += 18;
        // hue strip for any colour
        for (int i = 0; i < 24; i++) R2D.rect(rx + rw * i / 24f, yy, rw / 24f + .5f, 8, 0, 0xff000000 | java.awt.Color.HSBtoRGB(i / 24f, .75f, 1f));
        drag(rx, yy - 2, rw, 12, p -> { float hue = Math.max(0, Math.min(1, (p[0] - rx) / rw)); HUE.set((double) hue); brushColor = 0xff000000 | java.awt.Color.HSBtoRGB(hue, .75f, 1f); });
        yy += 16;
        button("UNDO  (CTRL+Z)", rx, yy, rw, 20, false, () -> { CustomCircle.undo(); module.savePainting(); });
        yy += 26;
        float content = yy + scroll - top;
        R2D.popScissor();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
        R2D.rect(x + w - 6, top, 2, bottom - top, 1, 0x10ffffff);
        if (content > bottom - top) R2D.rect(x + w - 6, top + (bottom - top) * scroll / content, 2, (bottom - top) * (bottom - top) / content, 1, 0x66d9485f);
    }

    private void paintAt(float px, float py) {
        float u = (px - cx) / cs * CustomCircle.SIZE, v = (py - cy) / cs * CustomCircle.SIZE;
        float r = BRUSH.f();
        switch (tool) {
            case SMOOTH -> CustomCircle.smooth(u, v, r);
            default -> {
                if (Float.isNaN(lastX)) CustomCircle.stamp(u, v, r, STRENGTH.f(), brushColor, tool == Tool.ERASE);
                else CustomCircle.stroke(lastX, lastY, u, v, r, STRENGTH.f(), brushColor, tool == Tool.ERASE);
            }
        }
        lastX = u; lastY = v;
    }

    @Override
    protected boolean onPress(float x, float y, int button) {
        if (button == 0 && !locked && x >= cx && y >= cy && x < cx + cs && y < cy + cs) {
            CustomCircle.pushUndo();
            painting = true; lastX = Float.NaN;
            paintAt(x, y);
            return true;
        }
        return false;
    }

    @Override
    protected boolean onDragged(float x, float y, int button) {
        if (painting) { paintAt(x, y); return true; }
        return false;
    }

    @Override
    protected void onRelease(float x, float y, int button) {
        if (painting) { painting = false; lastX = Float.NaN; module.savePainting(); }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) { scroll -= (float) v * 30; return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_Z && (mods & GLFW.GLFW_MOD_CONTROL) != 0) { CustomCircle.undo(); module.savePainting(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void close() { module.savePainting(); super.close(); }
}
