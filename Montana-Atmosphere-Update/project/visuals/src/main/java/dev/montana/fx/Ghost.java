package dev.montana.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import dev.montana.render.Colors;
import dev.montana.render.Shaders;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.*;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Renders an entity model as a translucent glowing "ghost" (fresnel shader, no textures), used by the kill effect
 * and jump silhouettes. Every vertex colour is replaced by the effect colour.
 */
public final class Ghost extends RenderPhase {
    private Ghost() { super("montana_ghost", () -> {}, () -> {}); }

    public static boolean rendering;
    private static RenderLayer layer, depthLayer;
    private static VertexConsumerProvider.Immediate immediate;

    /** Colour pass: only the front-most surface survives the depth pre-pass, so the ghost reads as one solid body. */
    private static RenderLayer layer() {
        if (layer == null) {
            layer = RenderLayer.of("montana_ghost", VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.QUADS, 1 << 16, false, true,
                    RenderLayer.MultiPhaseParameters.builder()
                            .program(new ShaderProgram(Shaders.GHOST))
                            .transparency(TRANSLUCENT_TRANSPARENCY)
                            .cull(ENABLE_CULLING)
                            .writeMaskState(COLOR_MASK)
                            .depthTest(LEQUAL_DEPTH_TEST)
                            .build(false));
        }
        return layer;
    }

    /** Depth-only pre-pass of the whole model (body + outer skin layer + armour). */
    private static RenderLayer depthLayer() {
        if (depthLayer == null) {
            depthLayer = RenderLayer.of("montana_ghost_depth", VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL, VertexFormat.DrawMode.QUADS, 1 << 16, false, false,
                    RenderLayer.MultiPhaseParameters.builder()
                            .program(new ShaderProgram(Shaders.GHOST))
                            .transparency(NO_TRANSPARENCY)
                            .cull(ENABLE_CULLING)
                            .writeMaskState(DEPTH_MASK)
                            .depthTest(LEQUAL_DEPTH_TEST)
                            .build(false));
        }
        return depthLayer;
    }

    /** Render {@code e} at world position (x, y, z) with given colour (alpha = opacity), scale and extra yaw. */
    public static void render(Entity e, double x, double y, double z, float yaw, float scale, int argb, float tickDelta, float fresnel, boolean scanlines) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == null || (argb >>> 24) < 3) return;
        try {
            if (immediate == null) immediate = VertexConsumerProvider.immediate(new BufferAllocator(1 << 18));
            var cam = mc.gameRenderer.getCamera().getPos();
            MatrixStack ms = new MatrixStack();
            ms.translate(x - cam.x, y - cam.y, z - cam.z);
            if (scale != 1f) ms.scale(scale, scale, scale);
            int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, a = argb >>> 24;
            VertexConsumerProvider depthOnly = l -> new Tint(immediate.getBuffer(depthLayer()), r, g, b, 255);
            VertexConsumerProvider tinted = l -> new Tint(immediate.getBuffer(layer()), r, g, b, a);
            net.minecraft.client.gl.ShaderProgram p = Shaders.program(Shaders.GHOST);
            Shaders.set(p, "GhostParams", 1.25f, fresnel, 0.22f, scanlines ? 1 : 0);
            Shaders.set(p, "Time", Montana.time());
            // keep the dead/hurt pose out of the ghost
            int hurt = 0, death = 0;
            if (e instanceof LivingEntity le) { hurt = le.hurtTime; death = le.deathTime; le.hurtTime = 0; le.deathTime = 0; }
            boolean wasInvisible = e.isInvisible();
            try {
                var dispatcher = mc.getEntityRenderDispatcher();
                @SuppressWarnings({"unchecked", "rawtypes"})
                net.minecraft.client.render.entity.EntityRenderer<Entity, ?> renderer = (net.minecraft.client.render.entity.EntityRenderer) dispatcher.getRenderer(e);
                rendering=true;
                try {
                    renderState(renderer, e, tickDelta, ms, depthOnly, yaw);
                    immediate.draw();
                    renderState(renderer, e, tickDelta, ms, tinted, yaw);
                } finally { rendering=false; }
            } finally {
                if (e instanceof LivingEntity le) { le.hurtTime = hurt; le.deathTime = death; }
            }
            RenderSystem.enableBlend();
            immediate.draw();
        } catch (Throwable t) {
            Montana.LOG.warn("ghost render failed", t);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderState(net.minecraft.client.render.entity.EntityRenderer renderer, Entity e, float td, MatrixStack ms, VertexConsumerProvider vcp, float yaw) {
        var state = renderer.getAndUpdateRenderState(e, td);
        if (state instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState ls) { ls.deathTime = 0; ls.hurt = false; ls.invisibleToPlayer = false; ls.yawDegrees = 0; ls.bodyYaw = yaw; }
        if (state instanceof net.minecraft.client.render.entity.state.EntityRenderState es) { es.displayName = null; es.onFire = false; }
        renderer.render(state, ms, vcp, LightmapTextureManager.MAX_LIGHT_COORDINATE);
    }

    /** Vertex consumer that replaces vertex colours. */
    private record Tint(VertexConsumer d, int r, int g, int b, int a) implements VertexConsumer {
        public VertexConsumer vertex(float x, float y, float z) { d.vertex(x, y, z); return this; }
        public VertexConsumer color(int rr, int gg, int bb, int aa) { d.color(r, g, b, a * aa / 255); return this; }
        public VertexConsumer texture(float u, float v) { d.texture(u, v); return this; }
        public VertexConsumer overlay(int u, int v) { d.overlay(u, v); return this; }
        public VertexConsumer light(int u, int v) { d.light(u, v); return this; }
        public VertexConsumer normal(float x, float y, float z) { d.normal(x, y, z); return this; }
    }

    public static int tint(int color, float alpha) { return Colors.mulAlpha(color | 0xff000000, alpha); }
}
