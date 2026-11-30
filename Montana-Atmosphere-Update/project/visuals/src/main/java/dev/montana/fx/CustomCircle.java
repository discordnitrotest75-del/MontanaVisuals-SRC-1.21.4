package dev.montana.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import dev.montana.render.Shaders;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** User-painted jump-circle image (premultiplied-free RGBA canvas) with brush tools, undo and world rendering. */
public final class CustomCircle {
    public static final int SIZE = 128;
    public static final Identifier ID = Identifier.of("montana", "dynamic/custom_circle");
    private static final float[] R = new float[SIZE * SIZE], G = new float[SIZE * SIZE], B = new float[SIZE * SIZE], A = new float[SIZE * SIZE];
    private static final ArrayDeque<float[][]> UNDO = new ArrayDeque<>();
    private static NativeImageBackedTexture texture;
    private static boolean dirty = true, initialised;

    private CustomCircle() {}

    public static void ensureDefault() {
        if (initialised) return;
        initialised = true;
        defaultRing();
    }

    /** Glowing two-tone ring like the editor reference. */
    public static void defaultRing() {
        clear();
        float c = SIZE / 2f, rad = SIZE * 0.31f;
        for (int i = 0; i < 360; i += 2) {
            double a = Math.toRadians(i);
            int col = (i > 300 || i < 40) ? 0xff22d3ee : 0xfffb7185;
            stamp((float) (c + Math.cos(a) * rad), (float) (c + Math.sin(a) * rad), 6.5f, 0.9f, col, false);
        }
        dirty = true;
    }

    public static void clear() { java.util.Arrays.fill(A, 0); java.util.Arrays.fill(R, 0); java.util.Arrays.fill(G, 0); java.util.Arrays.fill(B, 0); dirty = true; }

    public static void pushUndo() {
        UNDO.push(new float[][]{R.clone(), G.clone(), B.clone(), A.clone()});
        while (UNDO.size() > 40) UNDO.removeLast();
    }

    public static boolean undo() {
        float[][] s = UNDO.poll();
        if (s == null) return false;
        System.arraycopy(s[0], 0, R, 0, R.length); System.arraycopy(s[1], 0, G, 0, G.length);
        System.arraycopy(s[2], 0, B, 0, B.length); System.arraycopy(s[3], 0, A, 0, A.length);
        dirty = true;
        return true;
    }

    /** Soft round brush. erase=true removes paint. */
    public static void stamp(float px, float py, float radius, float strength, int argb, boolean erase) {
        float cr = (argb >> 16 & 255) / 255f, cg = (argb >> 8 & 255) / 255f, cb = (argb & 255) / 255f;
        int x0 = (int) Math.floor(px - radius - 1), x1 = (int) Math.ceil(px + radius + 1), y0 = (int) Math.floor(py - radius - 1), y1 = (int) Math.ceil(py + radius + 1);
        for (int y = Math.max(0, y0); y <= Math.min(SIZE - 1, y1); y++)
            for (int x = Math.max(0, x0); x <= Math.min(SIZE - 1, x1); x++) {
                float d = (float) Math.hypot(x + .5f - px, y + .5f - py) / Math.max(.5f, radius);
                if (d >= 1) continue;
                float k = (1 - d * d) * strength;
                k = k * k * (3 - 2 * k);
                int i = y * SIZE + x;
                if (erase) { A[i] = Math.max(0, A[i] - k); continue; }
                float na = A[i] + k * (1 - A[i]);
                float w = na <= 1e-4f ? 1 : k / na;
                R[i] += (cr - R[i]) * w; G[i] += (cg - G[i]) * w; B[i] += (cb - B[i]) * w; A[i] = na;
            }
        dirty = true;
    }

    /** Paint a stroke between two points with evenly spaced stamps. */
    public static void stroke(float x0, float y0, float x1, float y1, float radius, float strength, int argb, boolean erase) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        int n = Math.max(1, (int) (len / Math.max(.6f, radius * .3f)));
        for (int i = 1; i <= n; i++) { float t = i / (float) n; stamp(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, radius, strength * .55f, argb, erase); }
    }

    /** Blur the alpha/colour slightly (Smooth tool). */
    public static void smooth(float px, float py, float radius) {
        float[] na = A.clone(), nr = R.clone(), ng = G.clone(), nb = B.clone();
        int x0 = (int) (px - radius), x1 = (int) (px + radius), y0 = (int) (py - radius), y1 = (int) (py + radius);
        for (int y = Math.max(1, y0); y <= Math.min(SIZE - 2, y1); y++)
            for (int x = Math.max(1, x0); x <= Math.min(SIZE - 2, x1); x++) {
                if (Math.hypot(x - px, y - py) > radius) continue;
                float sa = 0, sr = 0, sg = 0, sb = 0;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { int j = (y + dy) * SIZE + x + dx; sa += A[j]; sr += R[j] * A[j]; sg += G[j] * A[j]; sb += B[j] * A[j]; }
                int i = y * SIZE + x;
                na[i] = sa / 9; if (sa > 1e-4f) { nr[i] = sr / sa; ng[i] = sg / sa; nb[i] = sb / sa; }
            }
        System.arraycopy(na, 0, A, 0, A.length); System.arraycopy(nr, 0, R, 0, R.length); System.arraycopy(ng, 0, G, 0, G.length); System.arraycopy(nb, 0, B, 0, B.length);
        dirty = true;
    }

    /** Make the drawing radially symmetric-free mirror (handy for clean shapes). */
    public static void mirror() {
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE / 2; x++) {
            int i = y * SIZE + x, j = y * SIZE + (SIZE - 1 - x);
            if (A[i] >= A[j]) { R[j] = R[i]; G[j] = G[i]; B[j] = B[i]; A[j] = A[i]; } else { R[i] = R[j]; G[i] = G[j]; B[i] = B[j]; A[i] = A[j]; }
        }
        dirty = true;
    }

    public static Identifier texture() {
        ensureDefault();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (texture == null) {
            texture = new NativeImageBackedTexture(SIZE, SIZE, true);
            mc.getTextureManager().registerTexture(ID, texture);
            dirty = true;
        }
        if (dirty) {
            NativeImage img = texture.getImage();
            if (img != null) {
                for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
                    int i = y * SIZE + x;
                    int a = (int) (Math.min(1, A[i]) * 255), r = (int) (R[i] * 255), g = (int) (G[i] * 255), b = (int) (B[i] * 255);
                    img.setColorArgb(x, y, a << 24 | r << 16 | g << 8 | b);
                }
                texture.upload();
                texture.setFilter(true, false);
            }
            dirty = false;
        }
        return ID;
    }

    public static int textureGlId() {
        texture();
        return texture.getGlId();
    }

    // ------------------------------------------------------------------ persistence
    public static String serialize() {
        byte[] raw = new byte[SIZE * SIZE * 4];
        for (int i = 0; i < SIZE * SIZE; i++) {
            raw[i * 4] = (byte) (R[i] * 255); raw[i * 4 + 1] = (byte) (G[i] * 255); raw[i * 4 + 2] = (byte) (B[i] * 255); raw[i * 4 + 3] = (byte) (Math.min(1, A[i]) * 255);
        }
        Deflater d = new Deflater(9);
        d.setInput(raw); d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    public static void deserialize(String s) {
        if (s == null || s.isBlank()) return;
        try {
            byte[] data = Base64.getDecoder().decode(s);
            Inflater inf = new Inflater();
            inf.setInput(data);
            byte[] raw = new byte[SIZE * SIZE * 4];
            int n = 0;
            while (!inf.finished() && n < raw.length) n += inf.inflate(raw, n, raw.length - n);
            inf.end();
            if (n != raw.length) return;
            for (int i = 0; i < SIZE * SIZE; i++) {
                R[i] = (raw[i * 4] & 255) / 255f; G[i] = (raw[i * 4 + 1] & 255) / 255f; B[i] = (raw[i * 4 + 2] & 255) / 255f; A[i] = (raw[i * 4 + 3] & 255) / 255f;
            }
            initialised = true;
            dirty = true;
        } catch (Exception e) {
            Montana.LOG.warn("custom circle data ignored", e);
        }
    }

    // ------------------------------------------------------------------ world rendering
    /** Draw the painted image flat on the ground. glow: halo size (0..1), strength (0..1). */
    public static void renderGround(double x, double y, double z, double halfSize, double rot, float alpha, boolean glow, float glowSize, float glowStrength) {
        if (alpha <= 0.003f) return;
        texture();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, textureGlId());
        ShaderProgram p = Shaders.use(Shaders.CIRCLETEX);
        Shaders.set(p, "CircleParams", glow ? glowSize : 0f, glow ? glowStrength : 0f, alpha, 0f);
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        double c = Math.cos(rot) * halfSize, s = Math.sin(rot) * halfSize;
        float ox = (float) (x - W3D.cx), oy = (float) (y - W3D.cy), oz = (float) (z - W3D.cz);
        b.vertex(ox + (float) (-c + s), oy, oz + (float) (-s - c)).texture(0, 0).color(-1);
        b.vertex(ox + (float) (-c - s), oy, oz + (float) (-s + c)).texture(0, 1).color(-1);
        b.vertex(ox + (float) (c - s), oy, oz + (float) (s + c)).texture(1, 1).color(-1);
        b.vertex(ox + (float) (c + s), oy, oz + (float) (s - c)).texture(1, 0).color(-1);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
    }
}
