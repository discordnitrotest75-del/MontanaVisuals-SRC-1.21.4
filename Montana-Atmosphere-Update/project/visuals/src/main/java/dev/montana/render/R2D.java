package dev.montana.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayDeque;

/**
 * 2D-рендер интерфейса на шейдерах: скругления, тени, обводки, стекло — со сглаживанием.
 * Координаты в «юнитах» дизайна 1920x1080 (масштабируются под окно и настройку масштаба).
 */
public final class R2D {
    public static DrawContext ctx;
    /** Множитель прозрачности (анимации появления). */
    public static float alpha = 1f;
    private static float f = 1f; // юнит -> пиксели буфера
    private static float guiK = 1f; // юнит -> GUI-пиксели
    private static final ArrayDeque<int[]> SCISSOR = new ArrayDeque<>();
    public static float uiScale = 1f;

    private R2D() {}

    /** Начать рисование в юнитах. scaleMul — доп. масштаб (например, у HUD-виджета). */
    public static void begin(DrawContext c) {
        ctx = c;
        MinecraftClient mc = MinecraftClient.getInstance();
        float fbH = mc.getWindow().getFramebufferHeight();
        f = Math.max(0.5f, fbH / 1080f * uiScale * 1.35f);
        guiK = f / (float) mc.getWindow().getScaleFactor();
        c.getMatrices().push();
        c.getMatrices().scale(guiK, guiK, 1f);
        alpha = 1f;
    }

    public static void end() {
        flushVanilla();
        if (ctx != null) ctx.getMatrices().pop();
        while (!SCISSOR.isEmpty()) popScissor();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableDepthTest();
        ctx = null;
    }

    public static float unit() { return f; }
    public static float width() { return MinecraftClient.getInstance().getWindow().getFramebufferWidth() / f; }
    public static float height() { return MinecraftClient.getInstance().getWindow().getFramebufferHeight() / f; }

    /** Мышь в юнитах. */
    public static float mx(double guiX) { return (float) (guiX / guiK); }
    public static float my(double guiY) { return (float) (guiY / guiK); }
    public static float mouseX() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return (float) (mc.mouse.getX() / f);
    }
    public static float mouseY() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return (float) (mc.mouse.getY() / f);
    }

    static Matrix4f matrix() { return ctx.getMatrices().peek().getPositionMatrix(); }

    static int mul(int c) {
        if (alpha >= 0.999f) return c;
        return Colors.withAlpha(c, (int) ((c >>> 24) * Math.max(0, alpha)));
    }

    public static void flushVanilla() {
        if (ctx != null) ctx.draw();
    }

    static void state() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
    }

    // ------------------------------------------------------------ batched textured sprites (one texture)
    private static BufferBuilder spriteBuf;
    private static net.minecraft.util.Identifier spriteTex;

    /** Start a batch of textured sprites; only {@link #sprite} may be called until {@link #spritesEnd}. */
    public static void spritesBegin(net.minecraft.util.Identifier tex) {
        flushVanilla();
        spriteTex = tex;
        spriteBuf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
    }

    /** Rotated sprite centred at (cx, cy); size = half-extent, squash shortens the vertical axis (fake 3D tilt). */
    public static void sprite(float cx, float cy, float size, float rot, float squash, float u0, float v0, float u1, float v1, int color) {
        if (spriteBuf == null) return;
        color = mul(color);
        if ((color >>> 24) == 0) return;
        Matrix4f m = matrix();
        float c = (float) Math.cos(rot) * size, s = (float) Math.sin(rot) * size;
        float bx = -s * squash, by = c * squash;
        spriteBuf.vertex(m, cx - c - bx, cy - s - by, 0).texture(u0, v0).color(color);
        spriteBuf.vertex(m, cx - c + bx, cy - s + by, 0).texture(u0, v1).color(color);
        spriteBuf.vertex(m, cx + c + bx, cy + s + by, 0).texture(u1, v1).color(color);
        spriteBuf.vertex(m, cx + c - bx, cy + s - by, 0).texture(u1, v0).color(color);
    }

    public static void spritesEnd() {
        BufferBuilder b = spriteBuf;
        spriteBuf = null;
        if (b == null) return;
        net.minecraft.client.render.BuiltBuffer built = b.endNullable();
        if (built == null) return;
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, spriteTex);
        state();
        BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void push() { ctx.getMatrices().push(); }
    public static void pop() { ctx.getMatrices().pop(); }
    public static void translate(float x, float y) { ctx.getMatrices().translate(x, y, 0); }
    public static void scale(float s) { ctx.getMatrices().scale(s, s, 1f); }
    public static void scaleAt(float s, float cx, float cy) {
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().scale(s, s, 1f);
        ctx.getMatrices().translate(-cx, -cy, 0);
    }
    public static void rotateAt(float deg, float cx, float cy) {
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().multiply(new org.joml.Quaternionf().rotateZ((float) Math.toRadians(deg)));
        ctx.getMatrices().translate(-cx, -cy, 0);
    }

    // ------------------------------------------------------------ базовая фигура

    private static void shape(float x, float y, float w, float h, float rtl, float rtr, float rbr, float rbl,
                              int c1, int c2, int c3, int c4, float soft, float outline, float expand, float inner, boolean glass, float glassK, float refr, float rim) {
        if (w <= 0 || h <= 0) return;
        c1 = mul(c1); c2 = mul(c2); c3 = mul(c3); c4 = mul(c4);
        if (!glass && ((c1 | c2 | c3 | c4) >>> 24) == 0) return;
        flushVanilla();
        Matrix4f m = matrix();
        float e = expand;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        // c1 = левый верх, c2 = правый верх, c3 = правый низ, c4 = левый низ
        b.vertex(m, x - e, y - e, 0).texture(-e, -e).color(c1);
        b.vertex(m, x - e, y + h + e, 0).texture(-e, h + e).color(c4);
        b.vertex(m, x + w + e, y + h + e, 0).texture(w + e, h + e).color(c3);
        b.vertex(m, x + w + e, y - e, 0).texture(w + e, -e).color(c2);
        ShaderProgram p = Shaders.use(Shaders.RECT);
        Shaders.set(p, "RectSize", w, h);
        float mr = Math.min(w, h) / 2f;
        Shaders.set(p, "Radius", Math.min(rbr, mr), Math.min(rtr, mr), Math.min(rbl, mr), Math.min(rtl, mr));
        Shaders.set(p, "Params", soft, outline, 0.85f / f, inner);
        if (glass) {
            RenderSystem.setShaderTexture(0, Blur.texture());
            Shaders.set(p, "Glass", glassK, refr * f, rim, 1f);
        } else {
            Shaders.set(p, "Glass", 0, 0, 0, 0);
        }
        state();
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static void rect(float x, float y, float w, float h, float r, int color) {
        shape(x, y, w, h, r, r, r, r, color, color, color, color, 0, 0, 0, 0, false, 0, 0, 0);
    }

    public static void rect(float x, float y, float w, float h, float rtl, float rtr, float rbr, float rbl, int color) {
        shape(x, y, w, h, rtl, rtr, rbr, rbl, color, color, color, color, 0, 0, 0, 0, false, 0, 0, 0);
    }

    /** Вертикальный градиент. */
    public static void rectV(float x, float y, float w, float h, float r, int top, int bottom) {
        shape(x, y, w, h, r, r, r, r, top, top, bottom, bottom, 0, 0, 0, 0, false, 0, 0, 0);
    }

    /** Горизонтальный градиент. */
    public static void rectH(float x, float y, float w, float h, float r, int left, int right) {
        shape(x, y, w, h, r, r, r, r, left, right, right, left, 0, 0, 0, 0, false, 0, 0, 0);
    }

    public static void rect4(float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
        shape(x, y, w, h, r, r, r, r, tl, tr, br, bl, 0, 0, 0, 0, false, 0, 0, 0);
    }

    public static void outline(float x, float y, float w, float h, float r, float width, int color) {
        shape(x, y, w, h, r, r, r, r, color, color, color, color, 0, width, 0, 0, false, 0, 0, 0);
    }

    public static void outlineV(float x, float y, float w, float h, float r, float width, int top, int bottom) {
        shape(x, y, w, h, r, r, r, r, top, top, bottom, bottom, 0, width, 0, 0, false, 0, 0, 0);
    }

    public static void outlineH(float x, float y, float w, float h, float r, float width, int left, int right) {
        shape(x, y, w, h, r, r, r, r, left, right, right, left, 0, width, 0, 0, false, 0, 0, 0);
    }

    /** Мягкая тень / свечение вокруг прямоугольника. */
    public static void shadow(float x, float y, float w, float h, float r, float soft, int color) {
        shape(x, y, w, h, r, r, r, r, color, color, color, color, soft, 0, soft * 1.2f, 0, false, 0, 0, 0);
    }

    /** Стекло: размытый фон + оттенок (tint с альфой) + преломление по краям + блик. */
    public static void glass(float x, float y, float w, float h, float r, int tint, float refraction, float rim) {
        if (!Blur.ready()) {
            rect(x, y, w, h, r, Colors.withAlpha(tint, Math.max(200, Colors.alpha(tint))));
            return;
        }
        shape(x, y, w, h, r, r, r, r, tint, tint, tint, tint, 0, 0, 0, 0, true, 1f, refraction, rim);
    }

    public static void sector(float cx,float cy,float inner,float outer,double from,double to,int color){
        if(outer<=inner||to<=from)return;flushVanilla();state();
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_COLOR);var m=matrix();int c=mul(color),n=36;
        for(int i=0;i<n;i++){double a=from+(to-from)*i/n,d=from+(to-from)*(i+1)/n;
            b.vertex(m,cx+(float)Math.cos(a)*inner,cy+(float)Math.sin(a)*inner,0).color(c);
            b.vertex(m,cx+(float)Math.cos(a)*outer,cy+(float)Math.sin(a)*outer,0).color(c);
            b.vertex(m,cx+(float)Math.cos(d)*outer,cy+(float)Math.sin(d)*outer,0).color(c);
            b.vertex(m,cx+(float)Math.cos(d)*inner,cy+(float)Math.sin(d)*inner,0).color(c);
        }BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static void circle(float cx, float cy, float rad, int color) { rect(cx - rad, cy - rad, rad * 2, rad * 2, rad, color); }

    public static void ring(float cx, float cy, float rad, float width, int color) { outline(cx - rad, cy - rad, rad * 2, rad * 2, rad, width, color); }

    public static void glowCircle(float cx, float cy, float rad, float soft, int color) { shadow(cx - rad, cy - rad, rad * 2, rad * 2, rad, soft, color); }

    /** Линия с закруглёнными концами. */
    public static void line(float x1, float y1, float x2, float y2, float width, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        push();
        translate(x1, y1);
        ctx.getMatrices().multiply(new org.joml.Quaternionf().rotateZ((float) Math.atan2(dy, dx)));
        rect(-width / 2f, -width / 2f, len + width, width, width / 2f, color);
        pop();
    }

    // ------------------------------------------------------------ ножницы

    public static void pushScissor(float x, float y, float w, float h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Matrix4f m = matrix();
        // переводим через текущую матрицу в GUI-координаты, затем в пиксели буфера
        org.joml.Vector3f a = m.transformPosition(new org.joml.Vector3f(x, y, 0));
        org.joml.Vector3f bb = m.transformPosition(new org.joml.Vector3f(x + w, y + h, 0));
        double s = mc.getWindow().getScaleFactor();
        int fbH = mc.getWindow().getFramebufferHeight();
        int x0 = (int) Math.floor(a.x * s), y0 = (int) Math.floor(a.y * s), x1 = (int) Math.ceil(bb.x * s), y1 = (int) Math.ceil(bb.y * s);
        int[] r = {x0, y0, x1, y1};
        if (!SCISSOR.isEmpty()) {
            int[] p = SCISSOR.peek();
            r = new int[]{Math.max(p[0], x0), Math.max(p[1], y0), Math.min(p[2], x1), Math.min(p[3], y1)};
        }
        SCISSOR.push(r);
        flushVanilla();
        RenderSystem.enableScissor(r[0], fbH - r[3], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
    }

    public static void popScissor() {
        flushVanilla();
        SCISSOR.poll();
        if (SCISSOR.isEmpty()) {
            RenderSystem.disableScissor();
        } else {
            int[] r = SCISSOR.peek();
            int fbH = MinecraftClient.getInstance().getWindow().getFramebufferHeight();
            RenderSystem.enableScissor(r[0], fbH - r[3], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
        }
    }

    // ------------------------------------------------------------ предметы и головы

    public static void item(ItemStack stack, float x, float y, float size) {
        if (stack == null || stack.isEmpty()) return;
        push();
        translate(x, y);
        scale(size / 16f);
        RenderSystem.enableDepthTest();
        ctx.drawItem(stack, 0, 0);
        ctx.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, 0, 0);
        ctx.draw();
        pop();
    }

    public static void itemNoOverlay(ItemStack stack, float x, float y, float size) {
        if (stack == null || stack.isEmpty()) return;
        push();
        translate(x, y);
        scale(size / 16f);
        RenderSystem.enableDepthTest();
        ctx.drawItem(stack, 0, 0);
        ctx.draw();
        pop();
    }

    /** Голова игрока по скину. */
    public static void head(net.minecraft.util.Identifier skin, float x, float y, float size, float radius) {
        if (skin == null) return;
        flushVanilla();
        push();
        translate(x, y);
        scale(size / 8f);
        int col = mul(0xFFFFFFFF);
        net.minecraft.client.gui.PlayerSkinDrawer.draw(ctx, skin, 0, 0, 8, true, false, col);
        ctx.draw();
        pop();
    }
}
