package dev.montana.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Vector4f;

public final class Shaders {
    public static final ShaderProgramKey RECT = key("rect", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey LYRIC = key("lyric", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey LYRIC_GLASS = key("lyric_glass", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey SDF = key("sdf", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey BLUR = key("blur", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey SNOW = key("snow", VertexFormats.POSITION_COLOR);
    public static final ShaderProgramKey GLOW = key("glow", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey PATTERN = key("pattern", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey ITEMFX = key("itemfx", VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    public static final ShaderProgramKey GHOST = key("ghost", VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    public static final ShaderProgramKey CIRCLETEX = key("circletex", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey PUDDLE = key("puddle", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey SKY = key("sky", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey MOTIONBLUR = key("motionblur", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey POST = key("post", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey HANDFX = key("handfx", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey TARGET_SQUARE = key("target_square", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey LANDSCAPE = key("landscape", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey WALLPAPER = key("wallpaper", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey ISLAND = key("island", VertexFormats.POSITION_TEXTURE_COLOR);
    public static final ShaderProgramKey LIQUID = key("liquid", VertexFormats.POSITION_TEXTURE_COLOR);

    private static final Vector4f V4 = new Vector4f();

    private Shaders() {}

    private static ShaderProgramKey key(String n, VertexFormat f) {
        return new ShaderProgramKey(Identifier.of("montana", "core/" + n), f, Defines.EMPTY);
    }

    public static ShaderProgram use(ShaderProgramKey k) {
        return RenderSystem.setShader(k);
    }

    public static void set(ShaderProgram p, String name, float x) {
        if (p == null) return;
        GlUniform u = p.getUniform(name);
        if (u != null) u.set(x);
    }

    public static void set(ShaderProgram p, String name, float x, float y) {
        if (p == null) return;
        GlUniform u = p.getUniform(name);
        if (u != null) u.set(x, y);
    }

    public static void set(ShaderProgram p, String name, float x, float y, float z, float w) {
        if (p == null) return;
        GlUniform u = p.getUniform(name);
        if (u != null) u.set(V4.set(x, y, z, w));
    }

    public static void set(ShaderProgram p, String name, org.joml.Matrix4f m) {
        if (p == null) return;
        GlUniform u = p.getUniform(name);
        if (u != null) u.set(m);
    }

    public static void setColor(ShaderProgram p, String name, int argb) {
        set(p, name, Colors.r(argb), Colors.g(argb), Colors.b(argb), Colors.a(argb));
    }

    /** Получить программу без её активации (для настройки юниформов слоёв рендера). */
    public static ShaderProgram program(ShaderProgramKey k) {
        try {
            return net.minecraft.client.MinecraftClient.getInstance().getShaderLoader().getOrCreateProgram(k);
        } catch (Throwable t) {
            return null;
        }
    }
}
