package dev.montana.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Векторные иконки (Lucide, ISC) в SDF-атласе. */
public final class Icons {
    private static final Identifier TEX = Identifier.of("montana", "textures/icons.png");
    private static final Map<String, Integer> IDX = new HashMap<>();
    private static int cols = 16, rows = 12;
    private static float inner = 52, cell = 64;
    private static boolean loaded;

    private Icons() {}

    private static void ensure() {
        if (loaded) return;
        loaded = true;
        try {
            var res = MinecraftClient.getInstance().getResourceManager().getResource(Identifier.of("montana", "icons.json"));
            if (res.isEmpty()) return;
            JsonObject o;
            try (Reader r = new InputStreamReader(res.get().getInputStream(), StandardCharsets.UTF_8)) {
                o = JsonParser.parseReader(r).getAsJsonObject();
            }
            cols = o.get("cols").getAsInt();
            rows = o.get("rows").getAsInt();
            cell = o.get("cell").getAsFloat();
            inner = o.get("inner").getAsFloat();
            JsonObject ic = o.getAsJsonObject("icons");
            for (String k : ic.keySet()) IDX.put(k, ic.get(k).getAsInt());
            MinecraftClient.getInstance().getTextureManager().getTexture(TEX).setFilter(true, false);
        } catch (Exception ignored) {
        }
    }

    public static boolean has(String n) { ensure(); return IDX.containsKey(n); }

    /** Иконка размера size с центром в (cx, cy). */
    public static void draw(String name, float cx, float cy, float size, int color) { draw(name, cx, cy, size, color, 0f, 0f); }

    public static void draw(String name, float cx, float cy, float size, int color, float bold, float glow) {
        ensure();
        Integer i = IDX.get(name);
        if (i == null) i = IDX.get("circle");
        if (i == null) return;
        color = R2D.mul(color);
        if ((color >>> 24) < 3) return;
        R2D.flushVanilla();
        float full = size * cell / inner, h = full / 2f;
        float u0 = (i % cols) / (float) cols, v0 = (i / cols) / (float) rows, u1 = u0 + 1f / cols, v1 = v0 + 1f / rows;
        Matrix4f m = R2D.matrix();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(m, cx - h, cy - h, 0).texture(u0, v0).color(color);
        b.vertex(m, cx - h, cy + h, 0).texture(u0, v1).color(color);
        b.vertex(m, cx + h, cy + h, 0).texture(u1, v1).color(color);
        b.vertex(m, cx + h, cy - h, 0).texture(u1, v0).color(color);
        RenderSystem.setShaderTexture(0, TEX);
        ShaderProgram p = Shaders.use(Shaders.SDF);
        Shaders.set(p, "SdfParams", bold, glow, glow > 0 ? 0.3f : 0f, 0f);
        R2D.state();
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
}
