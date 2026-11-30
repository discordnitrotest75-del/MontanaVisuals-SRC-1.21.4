package dev.montana.render;

import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

/** Размытие фона (для стекла и подложки меню). Захват 1 раз за кадр по запросу. */
public final class Blur {
    private static SimpleFramebuffer a, b;
    private static long capturedFrame = -1;
    private static boolean ready;
    public static long frame;
    public static float radius = 8f;
    public static float brightness = 0.85f;
    public static float saturation = 1.1f;

    private Blur() {}

    public static boolean ready() { return ready && capturedFrame == frame; }

    public static int texture() { return a != null ? a.getColorAttachment() : 0; }

    /** Снять размытую копию текущего кадра (вызывать до рисования стеклянных панелей). */
    public static void capture() {
        if (capturedFrame == frame) return;
        capturedFrame = frame;
        MinecraftClient mc = MinecraftClient.getInstance();
        Framebuffer main = mc.getFramebuffer();
        int w = Math.max(1, main.textureWidth / 2), h = Math.max(1, main.textureHeight / 2);
        try {
            if (a == null) {
                a = new SimpleFramebuffer(w, h, false);
                b = new SimpleFramebuffer(w, h, false);
                a.setTexFilter(GL11.GL_LINEAR);
                b.setTexFilter(GL11.GL_LINEAR);
            } else if (a.textureWidth != w || a.textureHeight != h) {
                a.resize(w, h);
                b.resize(w, h);
                a.setTexFilter(GL11.GL_LINEAR);
                b.setTexFilter(GL11.GL_LINEAR);
            }
            RenderSystem.backupProjectionMatrix();
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, 1, 1, 0, -1, 1), ProjectionType.ORTHOGRAPHIC);
            Matrix4fStack mv = RenderSystem.getModelViewStack();
            mv.pushMatrix();
            mv.identity();
            RenderSystem.disableDepthTest();
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            pass(main.getColorAttachment(), a, 0, 0, 1f, 1f);
            int passes = Math.max(1, Math.round(radius / 3f));
            for (int i = 0; i < passes; i++) {
                float s = 1f + i * 0.85f;
                pass(a.getColorAttachment(), b, s / w, 0, 1f, 1f);
                boolean last = i == passes - 1;
                pass(b.getColorAttachment(), a, 0, s / h, last ? brightness : 1f, last ? saturation : 1f);
            }
            mv.popMatrix();
            RenderSystem.restoreProjectionMatrix();
            main.beginWrite(true);
            RenderSystem.enableBlend();
            ready = true;
        } catch (Throwable t) {
            ready = false;
            main.beginWrite(true);
        }
    }

    private static void pass(int srcTex, SimpleFramebuffer dst, float dx, float dy, float bright, float sat) {
        dst.beginWrite(true);
        RenderSystem.setShaderTexture(0, srcTex);
        ShaderProgram p = Shaders.use(Shaders.BLUR);
        Shaders.set(p, "Direction", dx, dy);
        Shaders.set(p, "BlurParams", bright, sat, 0, 0);
        BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        bb.vertex(0, 0, 0).texture(0, 1).color(-1);
        bb.vertex(0, 1, 0).texture(0, 0).color(-1);
        bb.vertex(1, 1, 0).texture(1, 0).color(-1);
        bb.vertex(1, 0, 0).texture(1, 1).color(-1);
        BufferRenderer.drawWithGlobalProgram(bb.end());
    }
}
