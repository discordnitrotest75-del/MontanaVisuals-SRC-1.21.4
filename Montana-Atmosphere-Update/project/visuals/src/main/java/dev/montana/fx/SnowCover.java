package dev.montana.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.render.Colors;
import dev.montana.render.W3D;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Snow cover in the style of winter shader packs: a soft, rounded cap of snow on every
 * sky-exposed top surface (ground, roofs and stair steps, slabs, fence posts and rails, leaves).
 * Purely visual and local: nothing is placed in the world, nothing is sent to the server and
 * everything is depth-tested, so it is never visible through blocks.
 *
 * Columns are rescanned a few rows per tick into a fresh map that replaces the live one when the
 * pass is complete, so rendering never waits for the world. New columns fade in softly and the
 * outer ring fades out with distance. Caps on equal neighbours merge into one continuous sheet;
 * free edges get a rounded lip that hangs slightly over the block, like real snow on a roof.
 */
public final class SnowCover {
    private static final int[] NDX = {0, 0, -1, 1}, NDZ = {-1, 1, 0, 0};

    private static final class Col {
        final int x, z;
        final float hash;
        int py;                     // block Y of the surface block
        double base = Double.NaN;   // top of a whole-footprint surface (absolute), NaN if none
        double maxTop;              // highest capped surface in the column (absolute)
        float[] parts;              // partial caps: x0, z0, x1, z1, localTop
        int partCount;
        int block, sky;             // light above the surface
        float appear;
        int open;                   // whole cap: free sides (1 north, 2 south, 4 west, 8 east)
        final float[] nTop = new float[4];
        float b00, b10, b11, b01, s00, s10, s11, s01, d00, d10, d11, d01;

        Col(int x, int z) {
            this.x = x;
            this.z = z;
            this.hash = hash(x * 7 + 3, z * 13 - 5);
        }
    }

    private static HashMap<Long, Col> live = new HashMap<>(), next = new HashMap<>();
    private static ClientWorld world;
    private static int centerX, centerZ, radius, ticks, scanZ = Integer.MIN_VALUE;
    private static float cover, thickness = .14f;
    private static boolean drifts = true, naturalOnly;
    private static float accumulationSeconds=60,driftAmount=.2f,glitter=.4f;
    private static String material="Пушистый";
    public static void options(float seconds,float drift,String surface,float glints,boolean onlyNatural){accumulationSeconds=seconds;driftAmount=drift;material=surface;glitter=glints;naturalOnly=onlyNatural;}

    private static long lastNanos;
    private static final ArrayList<float[]> rects = new ArrayList<>(), scratch = new ArrayList<>();

    private SnowCover() {}

    public static void clear() {
        live = new HashMap<>();
        next = new HashMap<>();
        world = null;
        scanZ = Integer.MIN_VALUE;
        cover = 0;
        ticks = 0;
        lastNanos = 0;
    }

    /** Called every client tick by Snowfall. A coverage of 0 slowly melts the cover away. */
    public static void tick(ClientWorld w, double px, double pz, double distance, float height, float coverage, boolean drift) {
        if (w == null) { clear(); return; }
        if (w != world) { clear(); world = w; }
        thickness = Math.max(.04f, height * 1.6f);
        drifts = drift;
        float target=naturalOnly?1:Math.max(0,Math.min(1f,coverage));
        if(accumulationSeconds<=0)cover=target;else if(cover<target)cover=Math.min(target,cover+.05f/Math.max(5,accumulationSeconds));else cover=Math.max(target,cover-.05f/30);
        int r = (int) Math.max(8, Math.min(48, distance));
        int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
        ticks++;
        if (scanZ == Integer.MIN_VALUE) {
            boolean moved = Math.abs(bx - centerX) > 3 || Math.abs(bz - centerZ) > 3;
            if (!live.isEmpty() && !moved && r == radius && ticks < 50) return;
            centerX = bx;
            centerZ = bz;
            radius = r;
            ticks = 0;
            scanZ = -r;
            next = new HashMap<>(live.size() + 64);
        }
        int rows = Math.max(2, (2 * radius + 1) / 10);
        for (int k = 0; k < rows && scanZ <= radius; k++, scanZ++) {
            int span = (int) Math.sqrt(Math.max(0, radius * radius - scanZ * scanZ));
            for (int dx = -span; dx <= span; dx++) sample(centerX + dx, centerZ + scanZ);
        }
        if (scanZ > radius) {
            finishPass();
            scanZ = Integer.MIN_VALUE;
        }
    }

    private static void sample(int x, int z) {
        ClientWorld w = world;
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return;
        int top = w.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
        if (top <= w.getBottomY()) return;
        BlockPos pos = new BlockPos(x, top - 1, z), up = pos.up();
        BlockState state = w.getBlockState(pos);
        boolean realSnow=state.isOf(Blocks.SNOW)||state.isOf(Blocks.SNOW_BLOCK)||w.getBlockState(up).isOf(Blocks.SNOW);
        if(naturalOnly&&!realSnow)return;
        if (state.isAir() || !state.getFluidState().isEmpty()) return;
        Col c = new Col(x, z);
        c.py = pos.getY();
        double lift = 0;
        BlockState above = w.getBlockState(up);
        if (above.isOf(Blocks.SNOW)) lift = above.get(SnowBlock.LAYERS) / 8.0;
        else if (!above.isAir()) {
            VoxelShape thin = above.getOutlineShape(w, up);
            if (!thin.isEmpty()) {
                Box tb = thin.getBoundingBox();
                if (tb.maxY <= .2 && tb.minX < .01 && tb.minZ < .01 && tb.maxX > .99 && tb.maxZ > .99) lift = tb.maxY;
            }
        }
        if (state.isFullCube(w, pos)) {
            c.base = c.py + 1 + lift;
            c.maxTop = c.base;
        } else {
            VoxelShape shape = state.getOutlineShape(w, pos);
            if (shape.isEmpty()) return;
            List<Box> boxes = shape.getBoundingBoxes();
            int n = Math.min(boxes.size(), 10);
            double best = Double.NaN, highest = -1e9;
            float[] parts = new float[30];
            int pc = 0;
            for (int i = 0; i < n; i++) {
                Box b = boxes.get(i);
                rects.clear();
                rects.add(new float[]{(float) b.minX, (float) b.minZ, (float) b.maxX, (float) b.maxZ});
                for (int j = 0; j < n && !rects.isEmpty(); j++) {
                    if (j == i) continue;
                    Box o = boxes.get(j);
                    if (o.minY < b.maxY - 1e-4) continue;
                    scratch.clear();
                    for (float[] r : rects) cut(r, (float) o.minX, (float) o.minZ, (float) o.maxX, (float) o.maxZ, scratch);
                    rects.clear();
                    rects.addAll(scratch);
                }
                for (float[] r : rects) {
                    if (r[2] - r[0] < .06f || r[3] - r[1] < .06f) continue;
                    double topY = c.py + b.maxY;
                    if (r[0] < .01f && r[1] < .01f && r[2] > .99f && r[3] > .99f) {
                        if (Double.isNaN(best) || topY > best) best = topY;
                    } else if (pc + 5 <= parts.length) {
                        parts[pc++] = r[0];
                        parts[pc++] = r[1];
                        parts[pc++] = r[2];
                        parts[pc++] = r[3];
                        parts[pc++] = (float) b.maxY;
                    }
                    highest = Math.max(highest, topY);
                }
            }
            if (Double.isNaN(best) && pc == 0) return;
            if (!Double.isNaN(best)) c.base = best + (best >= highest - 1e-4 ? lift : 0);
            c.parts = parts;
            c.partCount = pc / 5;
            c.maxTop = Math.max(highest, Double.isNaN(c.base) ? -1e9 : c.base);
        }
        c.block = w.getLightLevel(LightType.BLOCK, up);
        c.sky = w.getLightLevel(LightType.SKY, up);
        Col old = live.get(key(x, z));
        c.appear = old != null ? old.appear : 0f;
        next.put(key(x, z), c);
    }

    /** Free sides, wall drifts and smoothed corner light for the finished pass, then swap it in. */
    private static void finishPass() {
        HashMap<Long, Col> m = next;
        next = new HashMap<>();
        HashMap<Long, float[]> corners = new HashMap<>(m.size() * 2 + 16);
        for (Col c : m.values()) {
            for (int s = 0; s < 4; s++) {
                Col n = m.get(key(c.x + NDX[s], c.z + NDZ[s]));
                c.nTop[s] = n == null ? -99f : (float) (n.maxTop - c.py);
            }
            c.open = 0;
            if (!Double.isNaN(c.base)) {
                float b = (float) (c.base - c.py);
                for (int s = 0; s < 4; s++) if (c.nTop[s] < b - .05f) c.open |= 1 << s;
            }
            for (int k = 0; k < 4; k++) {
                float[] a = corners.computeIfAbsent(cornerKey(c, k), q -> new float[5]);
                a[0] += c.block;
                a[1] += c.sky;
                a[2] += 1;
            }
        }
        if (drifts) {
            for (Col c : m.values()) {
                if (Double.isNaN(c.base)) continue;
                float b = (float) (c.base - c.py);
                for (int s = 0; s < 4; s++) {
                    boolean wall=false;
                    var pos=new BlockPos(c.x+NDX[s],(int)Math.floor(c.base),c.z+NDZ[s]);
                    if(world!=null&&world.isChunkLoaded(pos.getX()>>4,pos.getZ()>>4))wall=!world.getBlockState(pos).getCollisionShape(world,pos).isEmpty();
                    if(c.nTop[s]<b+.9f&&!wall)continue;
                    mark(corners, c, s == 0 ? 0 : s == 1 ? 3 : s == 2 ? 0 : 1);
                    mark(corners, c, s == 0 ? 1 : s == 1 ? 2 : s == 2 ? 3 : 2);
                }
            }
        }
        for (Col c : m.values()) {
            for (int k = 0; k < 4; k++) {
                float[] a = corners.get(cornerKey(c, k));
                float bl = a == null ? c.block : a[0] / a[2], sk = a == null ? c.sky : a[1] / a[2];
                float dr = a != null && a[4] > 0 && !Double.isNaN(c.base) && Math.abs(a[3] - (float) c.base) < .06f ? 1f : 0f;
                switch (k) {
                    case 0 -> { c.b00 = bl; c.s00 = sk; c.d00 = dr; }
                    case 1 -> { c.b10 = bl; c.s10 = sk; c.d10 = dr; }
                    case 2 -> { c.b11 = bl; c.s11 = sk; c.d11 = dr; }
                    default -> { c.b01 = bl; c.s01 = sk; c.d01 = dr; }
                }
            }
        }
        live = m;
    }

    private static long cornerKey(Col c, int k) {
        return key(c.x + (k == 1 || k == 2 ? 1 : 0), c.z + (k >= 2 ? 1 : 0));
    }

    private static void mark(HashMap<Long, float[]> corners, Col c, int k) {
        float[] a = corners.get(cornerKey(c, k));
        if (a == null) return;
        a[3] = (float) c.base;
        a[4] = 1;
    }

    // ------------------------------------------------------------------ rendering

    public static void render(boolean sparkle) {
        HashMap<Long, Col> m = live;
        if (m.isEmpty() || cover < .01f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Math.min(.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        int dark = mc.world.getAmbientDarkness();
        float gamma = (float) (double) mc.options.getGamma().getValue();
        Fog fog = RenderSystem.getShaderFog();
        float fs = 1e6f, fe = 2e6f, fr = 1f, fg = 1f, fb = 1f, fa = 0f;
        if (fog != null) {
            fs = fog.start();
            fe = Math.max(fog.start() + 1f, fog.end());
            fr = fog.red();
            fg = fog.green();
            fb = fog.blue();
            fa = fog.alpha();
        }
        double R = radius;
        float t0 = thickness * cover, driftH = driftAmount * cover * (thickness / .14f);
        int oldBlend = W3D.blend;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (Col c : m.values()) {
            c.appear = Math.min(1f, c.appear + dt * 2f);
            double dx = c.x + .5 - W3D.cx, dz = c.z + .5 - W3D.cz, dy = c.maxTop - W3D.cy;
            double dh = Math.sqrt(dx * dx + dz * dz);
            float alpha = c.appear * (1f - smooth(R - 7, R, dh))*smooth(0,.12,cover);
            if (alpha < .02f) continue;
            float dist = (float) Math.sqrt(dh * dh + dy * dy);
            float fogK = fa <= 0f ? 0f : clamp01((dist - fs) / (fe - fs)) * fa * .85f;
            int k00 = snow(c.b00, c.s00, dark, gamma, alpha, fogK, fr, fg, fb);
            int k10 = snow(c.b10, c.s10, dark, gamma, alpha, fogK, fr, fg, fb);
            int k11 = snow(c.b11, c.s11, dark, gamma, alpha, fogK, fr, fg, fb);
            int k01 = snow(c.b01, c.s01, dark, gamma, alpha, fogK, fr, fg, fb);
            float ox = (float) (c.x - W3D.cx), oz = (float) (c.z - W3D.cz), oy = (float) (c.py - W3D.cy);
            if (!Double.isNaN(c.base)) {
                float y = (float) (c.base - W3D.cy);
                float t = t0 * (.82f + .36f * c.hash);
                float h00 = y + t + driftH * c.d00 + bump(c.x, c.z);
                float h10 = y + t + driftH * c.d10 + bump(c.x + 1, c.z);
                float h11 = y + t + driftH * c.d11 + bump(c.x + 1, c.z + 1);
                float h01 = y + t + driftH * c.d01 + bump(c.x, c.z + 1);
                cap(b, ox, oz, ox + 1, oz + 1, h00, h10, h11, h01, y, c.open, .035f, .05f, k00, k10, k11, k01);
                if (sparkle && dh < 13) glint(c, ox, oz, (h00 + h11) * .5f, alpha);
            }
            for (int i = 0; i < c.partCount; i++) {
                int p = i * 5;
                float x0 = c.parts[p], z0 = c.parts[p + 1], x1 = c.parts[p + 2], z1 = c.parts[p + 3], top = c.parts[p + 4];
                float wdt = Math.min(x1 - x0, z1 - z0), t = Math.min(t0 * .85f, .2f + wdt * .5f);
                int open = 0;
                if (z0 > .01f || c.nTop[0] < top - .05f) open |= 1;
                if (z1 < .99f || c.nTop[1] < top - .05f) open |= 2;
                if (x0 > .01f || c.nTop[2] < top - .05f) open |= 4;
                if (x1 < .99f || c.nTop[3] < top - .05f) open |= 8;
                float y = oy + top, h = y + t;
                int col = mix4(k00, k10, k11, k01);
                cap(b, ox + x0, oz + z0, ox + x1, oz + z1, h, h, h, h, y, open, Math.min(.03f, wdt * .18f), Math.min(.035f, wdt * .25f), col, col, col, col);
            }
        }
        W3D.blend = oldBlend;
        BuiltBuffer built = b.endNullable();
        if (built == null) return;
        var materialProgram=dev.montana.render.Shaders.program(dev.montana.render.Shaders.SNOW);
        if(materialProgram!=null){
            materialProgram=dev.montana.render.Shaders.use(dev.montana.render.Shaders.SNOW);
            float day=mc.world.getSkyAngle(1f)*(float)(Math.PI*2);
            dev.montana.render.Shaders.set(materialProgram,"SnowMaterial",material.equals("Мокрый")?1:0,material.equals("Ледяной")?1:0,glitter,W3D.time);
            dev.montana.render.Shaders.set(materialProgram,"SnowOrigin",(float)(W3D.cx%4096),(float)(W3D.cy%4096),(float)(W3D.cz%4096),0);
            dev.montana.render.Shaders.set(materialProgram,"SnowLight",(float)Math.cos(day),Math.max(.15f,(float)Math.sin(-day)),.25f,Math.max(.08f,(15-dark)/15f));
        }else RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            BufferRenderer.drawWithGlobalProgram(built);
        } finally {
            RenderSystem.depthMask(true);RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();
            RenderSystem.enableCull();
        }
    }

    /** One snow cap: top sheet, rounded bevel and a hanging lip on every free side. */
    private static void cap(BufferBuilder b, float x0, float z0, float x1, float z1, float h00, float h10, float h11, float h01,
                            float base, int open, float over, float bev, int c00, int c10, int c11, int c01) {
        float X0 = x0 - ((open & 4) != 0 ? over : 0), X1 = x1 + ((open & 8) != 0 ? over : 0);
        float Z0 = z0 - ((open & 1) != 0 ? over : 0), Z1 = z1 + ((open & 2) != 0 ? over : 0);
        float IX0 = X0 + ((open & 4) != 0 ? bev : 0), IX1 = X1 - ((open & 8) != 0 ? bev : 0);
        float IZ0 = Z0 + ((open & 1) != 0 ? bev : 0), IZ1 = Z1 - ((open & 2) != 0 ? bev : 0);
        v(b, IX0, h00, IZ0, c00);
        v(b, IX0, h01, IZ1, c01);
        v(b, IX1, h11, IZ1, c11);
        v(b, IX1, h10, IZ0, c10);
        if (open == 0) return;
        float drop = bev * .8f, bottom = base - .015f;
        int e00 = shade(c00, .93f), e10 = shade(c10, .93f), e11 = shade(c11, .93f), e01 = shade(c01, .93f);
        int s00 = shade(c00, .84f), s10 = shade(c10, .84f), s11 = shade(c11, .84f), s01 = shade(c01, .84f);
        int q00 = shade(c00, .72f), q10 = shade(c10, .72f), q11 = shade(c11, .72f), q01 = shade(c01, .72f);
        if ((open & 1) != 0) {
            v(b, IX0, h00, IZ0, c00); v(b, IX1, h10, IZ0, c10); v(b, X1, h10 - drop, Z0, e10); v(b, X0, h00 - drop, Z0, e00);
            v(b, X0, h00 - drop, Z0, s00); v(b, X1, h10 - drop, Z0, s10); v(b, X1, bottom, Z0, q10); v(b, X0, bottom, Z0, q00);
        }
        if ((open & 2) != 0) {
            v(b, IX0, h01, IZ1, c01); v(b, X0, h01 - drop, Z1, e01); v(b, X1, h11 - drop, Z1, e11); v(b, IX1, h11, IZ1, c11);
            v(b, X0, h01 - drop, Z1, s01); v(b, X0, bottom, Z1, q01); v(b, X1, bottom, Z1, q11); v(b, X1, h11 - drop, Z1, s11);
        }
        if ((open & 4) != 0) {
            v(b, IX0, h00, IZ0, c00); v(b, X0, h00 - drop, Z0, e00); v(b, X0, h01 - drop, Z1, e01); v(b, IX0, h01, IZ1, c01);
            v(b, X0, h00 - drop, Z0, s00); v(b, X0, bottom, Z0, q00); v(b, X0, bottom, Z1, q01); v(b, X0, h01 - drop, Z1, s01);
        }
        if ((open & 8) != 0) {
            v(b, IX1, h10, IZ0, c10); v(b, IX1, h11, IZ1, c11); v(b, X1, h11 - drop, Z1, e11); v(b, X1, h10 - drop, Z0, e10);
            v(b, X1, h10 - drop, Z0, s10); v(b, X1, h11 - drop, Z1, s11); v(b, X1, bottom, Z1, q11); v(b, X1, bottom, Z0, q10);
        }
    }

    /** Tiny view-dependent glints on fresh snow; they twinkle as the camera moves. */
    private static void glint(Col c, float ox, float oz, float y, float alpha) {
        float tw = (float) Math.sin(W3D.time * 2.1 + c.hash * 61.0 + W3D.cx * .7 + W3D.cz * .9);
        if (glitter<=0||tw < .93f) return;
        float k = (tw - .93f) / .07f;
        float gx = .18f + .64f * hash(c.x * 31 + 7, c.z * 17 + 3), gz = .18f + .64f * hash(c.x * 13 + 5, c.z * 29 + 11);
        int previous=W3D.blend;W3D.blend = W3D.ADD;
        W3D.sprite(W3D.cx + ox + gx, W3D.cy + y + .006, W3D.cz + oz + gz, .018f, Colors.withAlphaF(material.equals("Ледяной")?0xc8eeff:0xffffff, glitter * k * alpha));
        W3D.blend=previous;
    }

    private static void v(BufferBuilder b, float x, float y, float z, int c) {
        b.vertex(x, y, z).color(c);
    }

    /** Lit snow colour: follows block and sky light like vanilla, warm near torches, fogged with the world. */
    private static int snow(float block, float sky, int dark, float gamma, float alpha, float fogK, float fr, float fg, float fb) {
        float lsky = Math.max(0f, sky - dark);
        float l = curve(Math.max(block, lsky) / 15f, gamma);
        float bri = .06f + .94f * l;
        if(material.equals("Мокрый"))bri*=.82f;else if(material.equals("Ледяной"))bri*=.92f;
        float warm = clamp01((block - lsky) / 9f) * .55f;
        float r = (.93f + .07f * warm) * bri, g = (.955f - .07f * warm) * bri, bl = (1f - .24f * warm) * bri;
        r += (fr - r) * fogK;
        g += (fg - g) * fogK;
        bl += (fb - bl) * fogK;
        return ((int) (clamp01(alpha) * 255f) << 24) | (c255(r) << 16) | (c255(g) << 8) | c255(bl);
    }

    private static float curve(float f, float gamma) {
        float x = f / (4f - 3f * f);
        float y = 1f - x;
        y = 1f - y * y * y * y;
        return x + (y - x) * Math.max(0f, Math.min(1f, gamma));
    }

    private static int shade(int c, float k) {
        int r = (int) (((c >> 16) & 255) * k), g = (int) (((c >> 8) & 255) * k), bl = (int) ((c & 255) * k);
        return (c & 0xff000000) | (r << 16) | (g << 8) | bl;
    }

    private static int mix4(int a, int b, int c, int d) {
        int al = ((a >>> 24) + (b >>> 24) + (c >>> 24) + (d >>> 24)) >> 2;
        int r = (((a >> 16) & 255) + ((b >> 16) & 255) + ((c >> 16) & 255) + ((d >> 16) & 255)) >> 2;
        int g = (((a >> 8) & 255) + ((b >> 8) & 255) + ((c >> 8) & 255) + ((d >> 8) & 255)) >> 2;
        int bl = ((a & 255) + (b & 255) + (c & 255) + (d & 255)) >> 2;
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    private static void cut(float[] r, float ox0, float oz0, float ox1, float oz1, ArrayList<float[]> out) {
        if (ox1 <= r[0] + 1e-4f || ox0 >= r[2] - 1e-4f || oz1 <= r[1] + 1e-4f || oz0 >= r[3] - 1e-4f) {
            out.add(r);
            return;
        }
        if (oz0 > r[1]) out.add(new float[]{r[0], r[1], r[2], oz0});
        if (oz1 < r[3]) out.add(new float[]{r[0], oz1, r[2], r[3]});
        float mz0 = Math.max(r[1], oz0), mz1 = Math.min(r[3], oz1);
        if (ox0 > r[0]) out.add(new float[]{r[0], mz0, ox0, mz1});
        if (ox1 < r[2]) out.add(new float[]{ox1, mz0, r[2], mz1});
    }

    private static float bump(int x, int z) {
        return (noise(x * .31, z * .31) - .5f) * .05f * cover;
    }

    private static float noise(double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        float a = hash(ix, iz), b = hash(ix + 1, iz), c = hash(ix, iz + 1), d = hash(ix + 1, iz + 1);
        double sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        return (float) (a + (b - a) * sx + (c - a) * sz + (a - b - c + d) * sx * sz);
    }

    private static float hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xffffff) / (float) 0xffffff;
    }

    private static float smooth(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return (float) (t * t * (3 - 2 * t));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : v > 1f ? 1f : v;
    }

    private static int c255(float v) {
        return (int) (clamp01(v) * 255f + .5f);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }
}
