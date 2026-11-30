package dev.montana.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Рендер эффектов в мире. Все примитивы — мягкие «неоновые» формы, считаемые в шейдере,
 * без текстур и ванильных частиц. Отсечение граней выключено, поэтому эффекты видны с любого ракурса.
 */
public final class W3D {
    public static final int ADD = 0, ALPHA = 1;
    // 0 add+depth, 1 alpha+depth, 2 add+nodepth, 3 alpha+nodepth
    private static final BufferAllocator[] GLOW_ALLOC = new BufferAllocator[4];
    private static final BufferBuilder[] GLOW = new BufferBuilder[4];
    private static final BufferAllocator[] FILL_ALLOC = new BufferAllocator[3];
    private static final BufferBuilder[] FILL = new BufferBuilder[3];
    /** Opaque geometry (writes depth, so volumetric models sort correctly). */
    public static boolean solid;

    public static double cx, cy, cz;
    public static float rx, ry, rz, ux, uy, uz, fx, fy, fz;
    public static float dt, time;
    public static int blend = ADD;
    public static boolean active;
    private static double effectDistance=192;

    private W3D() {}

    public static void begin(Camera cam, float frameDt, float t) {
        Vec3d p = cam.getPos();
        cx = p.x;
        cy = p.y;
        cz = p.z;
        Quaternionf q = cam.getRotation();
        Vector3f r = new Vector3f(1, 0, 0).rotate(q), u = new Vector3f(0, 1, 0).rotate(q), f = new Vector3f(0, 0, -1).rotate(q);
        // Camera rotation в 1.21.4: оси камеры
        rx = r.x; ry = r.y; rz = r.z;
        ux = u.x; uy = u.y; uz = u.z;
        fx = f.x; fy = f.y; fz = f.z;
        dt = dev.montana.fx.RenderSafety.delta(frameDt);
        effectDistance=Math.min(net.minecraft.client.MinecraftClient.getInstance().options.getViewDistance().getValue()*16.0,64+128*dev.montana.modules.Optimization.fxScale());
        time = t;
        solid = false;
        blend = ADD;
        active = true;RenderSystem.setShaderColor(1f,1f,1f,1f);
    }

    private static BufferBuilder glow() {
        int i = blend == ALPHA ? 1 : 0;
        if (GLOW[i] == null) {
            if (GLOW_ALLOC[i] == null) GLOW_ALLOC[i] = new BufferAllocator(1 << 20);
            GLOW[i] = new BufferBuilder(GLOW_ALLOC[i], VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        }
        return GLOW[i];
    }

    private static BufferBuilder fill() {
        int i = solid ? 2 : 0;
        if (FILL[i] == null) {
            if (FILL_ALLOC[i] == null) FILL_ALLOC[i] = new BufferAllocator(1 << 19);
            FILL[i] = new BufferBuilder(FILL_ALLOC[i], VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        }
        return FILL[i];
    }

    // ------------------------------------------------------------ textured sprites (one atlas per frame)
    private static BufferAllocator TEX_ALLOC;
    private static BufferBuilder TEX;
    private static net.minecraft.util.Identifier texId;

    /**
     * Camera-facing textured quad. {@code size} = half-extent in blocks, {@code rot} spins it in the view plane,
     * {@code squash} (0..1) shortens its vertical axis so it reads as a tumbling 3D flake. UVs pick an atlas cell.
     * Drawn together with the translucent fills (depth-tested, no depth writes).
     */
    public static void texSprite(net.minecraft.util.Identifier tex, double x, double y, double z, float size, double rot, float squash,
                                 float u0, float v0, float u1, float v1, int color) {
        if ((color >>> 24) < 2 || size <= 0 || tex == null || !visibleSprite(x,y,z,size)) return;
        if (TEX != null && !tex.equals(texId)) return;
        if (TEX == null) {
            if (TEX_ALLOC == null) TEX_ALLOC = new BufferAllocator(1 << 19);
            TEX = new BufferBuilder(TEX_ALLOC, VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            texId = tex;
        }
        double c = Math.cos(rot) * size, s = Math.sin(rot) * size;
        double ax = rx * c + ux * s, ay = ry * c + uy * s, az = rz * c + uz * s;
        double bx = (ux * c - rx * s) * squash, by = (uy * c - ry * s) * squash, bz = (uz * c - rz * s) * squash;
        gv(TEX, x - ax + bx, y - ay + by, z - az + bz, u0, v0, color);
        gv(TEX, x - ax - bx, y - ay - by, z - az - bz, u0, v1, color);
        gv(TEX, x + ax - bx, y + ay - by, z + az - bz, u1, v1, color);
        gv(TEX, x + ax + bx, y + ay + by, z + az + bz, u1, v0, color);
    }

    /** Нарисовать всё накопленное. */
    public static void flush() {
        try {
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        if (FILL[2] != null) {
            BuiltBuffer sb = FILL[2].endNullable();
            FILL[2] = null;
            if (sb != null) {
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
                BufferRenderer.drawWithGlobalProgram(sb);
            }
        }
        RenderSystem.depthMask(false);
        for (int i = 0; i < 2; i++) {
            if (FILL[i] == null) continue;
            BuiltBuffer bb = FILL[i].endNullable();
            FILL[i] = null;
            if (bb == null) continue;
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferRenderer.drawWithGlobalProgram(bb);
        }
        if (TEX != null) {
            BuiltBuffer tb = TEX.endNullable();
            TEX = null;
            if (tb != null) {
                RenderSystem.enableDepthTest();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
                RenderSystem.setShaderTexture(0, texId);
                BufferRenderer.drawWithGlobalProgram(tb);
            }
        }
        for (int i = 0; i < 2; i++) {
            if (GLOW[i] == null) continue;
            BuiltBuffer bb = GLOW[i].endNullable();
            GLOW[i] = null;
            if (bb == null) continue;
            RenderSystem.enableDepthTest();
            if ((i & 1) == 0) RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
            else RenderSystem.defaultBlendFunc();
            ShaderProgram p = Shaders.use(Shaders.GLOW);
            Shaders.set(p, "GlowParams", 0.32f, 1.9f, 0.55f, 0f);
            BufferRenderer.drawWithGlobalProgram(bb);
        }
        } finally {
            discardPending();restoreState();active=false;solid=false;blend=ADD;
        }
    }
    private static void discard(BufferBuilder b){if(b!=null)try{BuiltBuffer pending=b.endNullable();if(pending!=null)pending.close();}catch(RuntimeException ignored){}}
    private static void discardPending(){for(int i=0;i<GLOW.length;i++){BufferBuilder b=GLOW[i];GLOW[i]=null;discard(b);}for(int i=0;i<FILL.length;i++){BufferBuilder b=FILL[i];FILL[i]=null;discard(b);}BufferBuilder b=TEX;TEX=null;texId=null;discard(b);}
    public static void restoreState(){RenderSystem.setShaderColor(1,1,1,1);RenderSystem.defaultBlendFunc();RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();}

    /** Шейдерный узор на шести сторонах блока. */
    public static void patternBox(double x,double y,double z,int type,float scale,float speed,float opacity,int c1,int c2,int c3,boolean running,boolean wave){
        double x0=x-.003,y0=y-.003,z0=z-.003,x1=x+1.003,y1=y+1.003,z1=z+1.003;
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.enableDepthTest();RenderSystem.depthMask(false);
        try {
        ShaderProgram program=Shaders.use(Shaders.PATTERN);Shaders.set(program,"Time",time);Shaders.set(program,"Pattern",type,scale,speed,1);Shaders.setColor(program,"PatColor1",c1);Shaders.setColor(program,"PatColor2",c2);Shaders.setColor(program,"PatExtra",c3);Shaders.set(program,"EdgeParams",.28f,running?1:0,.05f,wave?1:0);
        int white=Colors.withAlphaF(0xffffffff,opacity);BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        patternFace(b,x0,y0,z0,x1,y0,z0,x1,y1,z0,x0,y1,z0,white);patternFace(b,x0,y0,z1,x1,y0,z1,x1,y1,z1,x0,y1,z1,white);
        patternFace(b,x0,y0,z0,x0,y0,z1,x0,y1,z1,x0,y1,z0,white);patternFace(b,x1,y0,z0,x1,y0,z1,x1,y1,z1,x1,y1,z0,white);
        patternFace(b,x0,y0,z0,x1,y0,z0,x1,y0,z1,x0,y0,z1,white);patternFace(b,x0,y1,z0,x1,y1,z0,x1,y1,z1,x0,y1,z1,white);
        BufferRenderer.drawWithGlobalProgram(b.end());
        } finally {restoreState();}
    }
    private static void patternFace(BufferBuilder b,double x0,double y0,double z0,double x1,double y1,double z1,double x2,double y2,double z2,double x3,double y3,double z3,int c){gv(b,x0,y0,z0,0,0,c);gv(b,x1,y1,z1,1,0,c);gv(b,x2,y2,z2,1,1,c);gv(b,x3,y3,z3,0,1,c);}

    // ------------------------------------------------------------ вершины

    private static void gv(BufferBuilder b, double x, double y, double z, float u, float v, int c) {
        b.vertex((float) (x - cx), (float) (y - cy), (float) (z - cz)).texture(u, v).color(c);
    }

    private static void fv(BufferBuilder b, double x, double y, double z, int c) {
        b.vertex((float) (x - cx), (float) (y - cy), (float) (z - cz)).color(c);
    }

    public static double dist2(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    // ------------------------------------------------------------ примитивы

    /** Светящаяся точка, всегда повёрнутая к камере. */
    public static boolean visibleSphere(double x,double y,double z,double radius){return dev.montana.fx.RenderSafety.sphere(x-cx,y-cy,z-cz,radius,fx,fy,fz,effectDistance);}
    private static boolean visibleSprite(double x,double y,double z,float size){return Float.isFinite(size)&&size>0&&visibleSphere(x,y,z,size*1.5);}
    public static void sprite(double x, double y, double z, float size, int color) {
        if ((color >>> 24) < 2 || !visibleSprite(x,y,z,size)) return;
        BufferBuilder b = glow();
        double ax = rx * size, ay = ry * size, az = rz * size, bx = ux * size, by = uy * size, bz = uz * size;
        gv(b, x - ax - bx, y - ay - by, z - az - bz, -1, -1, color);
        gv(b, x - ax + bx, y - ay + by, z - az + bz, -1, 1, color);
        gv(b, x + ax + bx, y + ay + by, z + az + bz, 1, 1, color);
        gv(b, x + ax - bx, y + ay - by, z + az - bz, 1, -1, color);
    }

    /** Светящаяся точка в заданной плоскости (оси a и b). */
    public static void spritePlane(double x, double y, double z, float size, int color, float ax0, float ay0, float az0, float bx0, float by0, float bz0) {
        if ((color >>> 24) < 2) return;
        BufferBuilder b = glow();
        double ax = ax0 * size, ay = ay0 * size, az = az0 * size, bx = bx0 * size, by = by0 * size, bz = bz0 * size;
        gv(b, x - ax - bx, y - ay - by, z - az - bz, -1, -1, color);
        gv(b, x - ax + bx, y - ay + by, z - az + bz, -1, 1, color);
        gv(b, x + ax + bx, y + ay + by, z + az + bz, 1, 1, color);
        gv(b, x + ax - bx, y + ay - by, z + az - bz, 1, -1, color);
    }

    /** Звезда-блик из двух скрещенных лучей + ядро. */
    public static void star(double x, double y, double z, float size, float angle, int color) {
        float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle);
        float ax = rx * ca + ux * sa, ay = ry * ca + uy * sa, az = rz * ca + uz * sa;
        float bx = -rx * sa + ux * ca, by = -ry * sa + uy * ca, bz = -rz * sa + uz * ca;
        BufferBuilder b = glow();
        float L = size, W = size * 0.16f;
        for (int k = 0; k < 2; k++) {
            float px = k == 0 ? ax : bx, py = k == 0 ? ay : by, pz = k == 0 ? az : bz;
            float qx = k == 0 ? bx : ax, qy = k == 0 ? by : ay, qz = k == 0 ? bz : az;
            gv(b, x - px * L - qx * W, y - py * L - qy * W, z - pz * L - qz * W, 5, -1, color);
            gv(b, x - px * L + qx * W, y - py * L + qy * W, z - pz * L + qz * W, 5, 1, color);
            gv(b, x + px * L + qx * W, y + py * L + qy * W, z + pz * L + qz * W, 5, 1, color);
            gv(b, x + px * L - qx * W, y + py * L - qy * W, z + pz * L - qz * W, 5, -1, color);
        }
        sprite(x, y, z, size * 0.5f, color);
    }

    /** Неоновая лента по точкам; ширина и цвет в каждой точке, лента повёрнута к камере. */
    public static void ribbon(double[] xs, double[] ys, double[] zs, float[] widths, int[] colors, int n) {
        if (n < 2) return;
        BufferBuilder b = glow();
        double pnx = 0, pny = 0, pnz = 0;
        for (int i = 0; i < n - 1; i++) {
            double dx = xs[i + 1] - xs[i], dy = ys[i + 1] - ys[i], dz = zs[i + 1] - zs[i];
            // направление к камере от середины
            double mx = (xs[i] + xs[i + 1]) / 2 - cx, my = (ys[i] + ys[i + 1]) / 2 - cy, mz = (zs[i] + zs[i + 1]) / 2 - cz;
            double nx = dy * mz - dz * my, ny = dz * mx - dx * mz, nz = dx * my - dy * mx;
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-7) { nx = pnx; ny = pny; nz = pnz; } else { nx /= len; ny /= len; nz /= len; }
            if (i > 0 && nx * pnx + ny * pny + nz * pnz < 0) { nx = -nx; ny = -ny; nz = -nz; }
            pnx = nx; pny = ny; pnz = nz;
            float w0 = widths[i], w1 = widths[i + 1];
            gv(b, xs[i] - nx * w0, ys[i] - ny * w0, zs[i] - nz * w0, 5, -1, colors[i]);
            gv(b, xs[i] + nx * w0, ys[i] + ny * w0, zs[i] + nz * w0, 5, 1, colors[i]);
            gv(b, xs[i + 1] + nx * w1, ys[i + 1] + ny * w1, zs[i + 1] + nz * w1, 5, 1, colors[i + 1]);
            gv(b, xs[i + 1] - nx * w1, ys[i + 1] - ny * w1, zs[i + 1] - nz * w1, 5, -1, colors[i + 1]);
        }
    }

    /** Линия-лента между двумя точками (неон). */
    public static void line(double x1, double y1, double z1, double x2, double y2, double z2, float w, int c1, int c2) {
        BufferBuilder b = glow();
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double mx = (x1 + x2) / 2 - cx, my = (y1 + y2) / 2 - cy, mz = (z1 + z2) / 2 - cz;
        double nx = dy * mz - dz * my, ny = dz * mx - dx * mz, nz = dx * my - dy * mx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-7) return;
        nx = nx / len * w; ny = ny / len * w; nz = nz / len * w;
        gv(b, x1 - nx, y1 - ny, z1 - nz, 5, -1, c1);
        gv(b, x1 + nx, y1 + ny, z1 + nz, 5, 1, c1);
        gv(b, x2 + nx, y2 + ny, z2 + nz, 5, 1, c2);
        gv(b, x2 - nx, y2 - ny, z2 - nz, 5, -1, c2);
    }

    /** Flat (non-glowing) line: plain alpha-blended quad, depth-tested, no neon shader. */
    public static void flatLine(double x1, double y1, double z1, double x2, double y2, double z2, float w, int c1, int c2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double mx = (x1 + x2) / 2 - cx, my = (y1 + y2) / 2 - cy, mz = (z1 + z2) / 2 - cz;
        double nx = dy * mz - dz * my, ny = dz * mx - dx * mz, nz = dx * my - dy * mx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-7) return;
        nx = nx / len * w; ny = ny / len * w; nz = nz / len * w;
        BufferBuilder b = fill();
        fv(b, x1 - nx, y1 - ny, z1 - nz, c1);
        fv(b, x1 + nx, y1 + ny, z1 + nz, c1);
        fv(b, x2 + nx, y2 + ny, z2 + nz, c2);
        fv(b, x2 - nx, y2 - ny, z2 - nz, c2);
    }

    /** Flat camera-facing polygon (6 = hexagon), centre colour fading to edge colour. No glow. */
    public static void flatDisc(double x, double y, double z, float r, int segs, double rot, int center, int edge) {
        for (int i = 0; i < segs; i++) {
            double a0 = rot + i * Math.PI * 2 / segs, a1 = rot + (i + 1) * Math.PI * 2 / segs;
            double c0 = Math.cos(a0) * r, s0 = Math.sin(a0) * r, c1 = Math.cos(a1) * r, s1 = Math.sin(a1) * r;
            tri(x, y, z, x + rx * c0 + ux * s0, y + ry * c0 + uy * s0, z + rz * c0 + uz * s0,
                    x + rx * c1 + ux * s1, y + ry * c1 + uy * s1, z + rz * c1 + uz * s1, center, edge, edge);
        }
    }

    /** Горизонтальное неоновое кольцо (segs = 4 — квадрат, 3 — треугольник, 64 — круг). */
    public static void ringH(double x, double y, double z, double r, float w, int segs, double rot, int color) {
        ringH(x, y, z, r, w, segs, rot, color, color, 0, 1);
    }

    /** Кольцо с градиентом цвета по окружности и возможностью дуги (from..to в долях окружности). */
    public static void ringH(double x, double y, double z, double r, float w, int segs, double rot, int c1, int c2, double from, double to) {
        BufferBuilder b = glow();
        double ri = Math.max(0.0005, r - w), ro = r + w;
        int n = Math.max(3, segs);
        int steps = (int) Math.max(1, Math.ceil(n * (to - from)));
        for (int i = 0; i < steps; i++) {
            double t0 = from + (to - from) * i / steps, t1 = from + (to - from) * (i + 1) / steps;
            double a0 = rot + Math.PI * 2 * t0, a1 = rot + Math.PI * 2 * t1;
            if (segs <= 8) { // многоугольник: вершины на углах
                a0 = rot + Math.PI * 2 * Math.floor(t0 * n + 1e-6) / n;
                a1 = rot + Math.PI * 2 * Math.floor(t0 * n + 1e-6 + 1) / n;
            }
            int ca = Colors.lerp(c1, c2, (float) ((i + 0.0) / steps)), cb = Colors.lerp(c1, c2, (float) ((i + 1.0) / steps));
            double c0 = Math.cos(a0), s0 = Math.sin(a0), cs1 = Math.cos(a1), s1 = Math.sin(a1);
            gv(b, x + c0 * ri, y, z + s0 * ri, 5, -1, ca);
            gv(b, x + c0 * ro, y, z + s0 * ro, 5, 1, ca);
            gv(b, x + cs1 * ro, y, z + s1 * ro, 5, 1, cb);
            gv(b, x + cs1 * ri, y, z + s1 * ri, 5, -1, cb);
            if (segs <= 8 && steps < n) i += 0;
        }
    }

    /** Вертикальная «стена» света по окружности: снизу color, вверх уходит в прозрачность. */
    public static void wallRing(double x, double y, double z, double r, double h, int segs, int bottom, int top) {
        BufferBuilder b = fill();
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs;
            double c0 = Math.cos(a0) * r, s0 = Math.sin(a0) * r, c1 = Math.cos(a1) * r, s1 = Math.sin(a1) * r;
            fv(b, x + c0, y, z + s0, bottom);
            fv(b, x + c0, y + h, z + s0, top);
            fv(b, x + c1, y + h, z + s1, top);
            fv(b, x + c1, y, z + s1, bottom);
        }
    }

    /** Мягкий светящийся диск на земле (центр яркий, к краю прозрачный). */
    public static void disc(double x, double y, double z, double r, int color) {
        BufferBuilder b = glow();
        gv(b, x - r, y, z - r, -1, -1, color);
        gv(b, x - r, y, z + r, -1, 1, color);
        gv(b, x + r, y, z + r, 1, 1, color);
        gv(b, x + r, y, z - r, 1, -1, color);
    }

    /** Заливка выпуклого четырёхугольника. */
    public static void quad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, double x4, double y4, double z4, int c1, int c2, int c3, int c4) {
        BufferBuilder b = fill();
        fv(b, x1, y1, z1, c1);
        fv(b, x2, y2, z2, c2);
        fv(b, x3, y3, z3, c3);
        fv(b, x4, y4, z4, c4);
    }

    public static void tri(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int c1, int c2, int c3) {
        quad(x1, y1, z1, x2, y2, z2, x3, y3, z3, x3, y3, z3, c1, c2, c3, c3);
    }

    /** Коробка: заливка (fill) с градиентом снизу-вверх. */
    public static void box(double x1, double y1, double z1, double x2, double y2, double z2, int bottom, int top) {
        quad(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, bottom, bottom, bottom, bottom);
        quad(x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, top, top, top, top);
        quad(x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, bottom, top, top, bottom);
        quad(x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, bottom, bottom, top, top);
        quad(x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, bottom, bottom, top, top);
        quad(x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, bottom, top, top, bottom);
    }

    /** Рёбра коробки неоновыми линиями. */
    public static void boxEdges(double x1, double y1, double z1, double x2, double y2, double z2, float w, int color) {
        double[][] p = {{x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}, {x1, y1, z2}, {x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
        int[][] e = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] q : e) line(p[q[0]][0], p[q[0]][1], p[q[0]][2], p[q[1]][0], p[q[1]][1], p[q[1]][2], w, color, color);
    }

    /** Кристалл-октаэдр (заливка с гранями разной яркости + светящееся ядро). */
    public static void crystal(double x, double y, double z, float s, double rot, int color) {
        if(!Float.isFinite(s)||s<=0||!Double.isFinite(rot))return;
        // No nested arrays or topology allocations in the per-frame crystal path.
        int old=blend;boolean wasSolid=solid;blend=ALPHA;solid=false;
        try {
            for(int i=0;i<4;i++){
                double a=rot+i*Math.PI*.5,b=a+Math.PI*.5;
                double ax=x+Math.cos(a)*s*.55,az=z+Math.sin(a)*s*.55;
                double bx=x+Math.cos(b)*s*.55,bz=z+Math.sin(b)*s*.55;
                float light=.57f+.32f*(float)(.5+.5*Math.cos(a-.8));
                int base=Colors.brighten(Colors.mulAlpha(color,.56f),light);
                int top=Colors.mulAlpha(Colors.lerp(color,0xffffffff,.24f),.82f);
                tri(x,y+s*1.65,z,ax,y,az,bx,y,bz,top,base,base);
                tri(x,y-s*1.2,z,bx,y,bz,ax,y,az,Colors.mulAlpha(base,.65f),base,base);
                int edge=Colors.mulAlpha(color,.55f);
                line(x,y+s*1.65,z,ax,y,az,s*.018f,top,edge);
                line(ax,y,az,x,y-s*1.2,z,s*.012f,edge,Colors.mulAlpha(edge,.2f));
            }
            blend=ADD;sprite(x,y,z,s*1.55f,Colors.mulAlpha(color,.16f));
        }finally{blend=old;solid=wasSolid;}

    }

    /** Сфера-точки: полупрозрачная оболочка из светящихся точек. */
    public static void dotSphere(double x, double y, double z, double r, int lat, int lon, float dot, double spin, int color, float offset) {
        for (int i = 1; i < lat; i++) {
            double phi = Math.PI * i / lat;
            double cr = Math.sin(phi) * r, yy = Math.cos(phi) * r;
            for (int j = 0; j < lon; j++) {
                double th = spin + Math.PI * 2 * j / lon + (i % 2) * Math.PI / lon;
                sprite(x + Math.cos(th) * cr, y + yy, z + Math.sin(th) * cr, dot, color);
            }
        }
    }

    /** Ring in the plane spanned by two unit axes (a, b) — e.g. camera right/up for a billboard shockwave. */
    public static void ringPlane(double x, double y, double z, double r, float w, int segs, double rot, int color,
                                 float ax, float ay, float az, float bx, float by, float bz) {
        BufferBuilder b = glow();
        double ri = Math.max(0.0005, r - w), ro = r + w;
        for (int i = 0; i < segs; i++) {
            double a0 = rot + Math.PI * 2 * i / segs, a1 = rot + Math.PI * 2 * (i + 1) / segs;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            gv(b, x + (ax * c0 + bx * s0) * ri, y + (ay * c0 + by * s0) * ri, z + (az * c0 + bz * s0) * ri, 5, -1, color);
            gv(b, x + (ax * c0 + bx * s0) * ro, y + (ay * c0 + by * s0) * ro, z + (az * c0 + bz * s0) * ro, 5, 1, color);
            gv(b, x + (ax * c1 + bx * s1) * ro, y + (ay * c1 + by * s1) * ro, z + (az * c1 + bz * s1) * ro, 5, 1, color);
            gv(b, x + (ax * c1 + bx * s1) * ri, y + (ay * c1 + by * s1) * ri, z + (az * c1 + bz * s1) * ri, 5, -1, color);
        }
    }

    /** Camera-facing ring (shockwave). */
    public static void ringBillboard(double x, double y, double z, double r, float w, int segs, int color) {
        ringPlane(x, y, z, r, w, segs, 0, color, rx, ry, rz, ux, uy, uz);
    }

    /** Soft glowing square tile lying on a horizontal plane (glow falls off towards the edges). */
    public static void tile(double x0, double y, double z0, double x1, double z1, int color) {
        BufferBuilder b = glow();
        double mx = (x0 + x1) / 2, mz = (z0 + z1) / 2, hx = (x1 - x0) / 2, hz = (z1 - z0) / 2;
        // centre fan of 4 quads so the radial glow shader produces a square-ish soft fill
        gv(b, mx - hx, y, mz - hz, -0.72f, -0.72f, color);
        gv(b, mx - hx, y, mz + hz, -0.72f, 0.72f, color);
        gv(b, mx + hx, y, mz + hz, 0.72f, 0.72f, color);
        gv(b, mx + hx, y, mz - hz, 0.72f, -0.72f, color);
    }

    /** Vertical gradient band around a circle drawn with glow quads (soft both ways). */
    public static void glowWall(double x, double y, double z, double r, double h, int segs, int bottom, int top) {
        BufferBuilder b = fill();
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs;
            double c0 = Math.cos(a0) * r, s0 = Math.sin(a0) * r, c1 = Math.cos(a1) * r, s1 = Math.sin(a1) * r;
            fv(b, x + c0, y, z + s0, bottom);
            fv(b, x + c0, y + h, z + s0, top);
            fv(b, x + c1, y + h, z + s1, top);
            fv(b, x + c1, y, z + s1, bottom);
        }
    }

    // ------------------------------------------------------------ shader-shaped sprites (kind encoded in uv.x offset)

    private static void kindQuad(double x, double y, double z, float size, float angle, int kind, int color,
                                 float ax0, float ay0, float az0, float bx0, float by0, float bz0) {
        if ((color >>> 24) < 2) return;
        float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle);
        float ax = (ax0 * ca + bx0 * sa) * size, ay = (ay0 * ca + by0 * sa) * size, az = (az0 * ca + bz0 * sa) * size;
        float bx = (-ax0 * sa + bx0 * ca) * size, by = (-ay0 * sa + by0 * ca) * size, bz = (-az0 * sa + bz0 * ca) * size;
        float o = kind * 10f;
        BufferBuilder b = glow();
        gv(b, x - ax - bx, y - ay - by, z - az - bz, o - 1, -1, color);
        gv(b, x - ax + bx, y - ay + by, z - az + bz, o - 1, 1, color);
        gv(b, x + ax + bx, y + ay + by, z + az + bz, o + 1, 1, color);
        gv(b, x + ax - bx, y + ay - by, z + az - bz, o + 1, -1, color);
    }

    /** Filled glowing five-point star facing the camera. */
    public static void star5(double x, double y, double z, float size, float angle, int color) {
        kindQuad(x, y, z, size, angle, 1, color, rx, ry, rz, ux, uy, uz);
    }

    /** Swirling galaxy disc facing the camera. */
    public static void galaxy(double x, double y, double z, float size, float angle, int color) {
        kindQuad(x, y, z, size, angle, 2, color, rx, ry, rz, ux, uy, uz);
    }

    public static void square(double x,double y,double z,float size,float angle,int color) {
        kindQuad(x,y,z,size,angle,5,color,rx,ry,rz,ux,uy,uz);
    }

    public static void heart(double x,double y,double z,float size,float angle,int color) {
        kindQuad(x,y,z,size,angle,4,color,rx,ry,rz,ux,uy,uz);
    }

    /** Galaxy disc lying flat on the ground. */
    public static void galaxyFlat(double x, double y, double z, float size, float angle, int color) {
        kindQuad(x, y, z, size, angle, 2, color, 1, 0, 0, 0, 0, 1);
    }

    /** Soft glowing hexagon outline lying on the ground (r = outer radius). */
    public static void hexGround(double x, double y, double z, double r, float angle, int color) {
        kindQuad(x, y, z, (float) (r / 0.78), angle, 3, color, 1, 0, 0, 0, 0, 1);
    }

    /** Lit 3D torus (a real ring with volume), shaded by a fixed light, plus a soft glow. */
    public static void torus(double x, double y, double z, double R, double r, int segs, int sides, double rot, float tiltX, float tiltZ, java.util.function.IntFunction<Integer> colorAt, float alpha) {
        double ctx = Math.cos(tiltX), stx = Math.sin(tiltX), ctz = Math.cos(tiltZ), stz = Math.sin(tiltZ);
        // Flat storage avoids thousands of small arrays per frame for a detailed torus.
        int count=(segs+1)*(sides+1);double[] ring=new double[count*6];int[] shade=new int[count];
        for (int i = 0; i <= segs; i++) {
            double u = rot + Math.PI * 2 * i / segs, cu = Math.cos(u), su = Math.sin(u);
            int base = colorAt.apply(i % segs);
            for (int j = 0; j <= sides; j++) {
                double v = Math.PI * 2 * j / sides, cv = Math.cos(v), sv = Math.sin(v);
                double px = (R + r * cv) * cu, py = r * sv, pz = (R + r * cv) * su;
                double nx = cv * cu, ny = sv, nz = cv * su;
                double py2 = py * ctx - pz * stx, pz2 = py * stx + pz * ctx, ny2 = ny * ctx - nz * stx, nz2 = ny * stx + nz * ctx;
                double px3 = px * ctz - py2 * stz, py3 = px * stz + py2 * ctz, nx3 = nx * ctz - ny2 * stz, ny3 = nx * stz + ny2 * ctz;
                int index=i*(sides+1)+j, k=index*6;ring[k]=x+px3;ring[k+1]=y+py3;ring[k+2]=z+pz2;ring[k+3]=nx3;ring[k+4]=ny3;ring[k+5]=nz2;
                double lambert=Math.max(0,nx3*-.35+ny3*.85+nz2*.4);
                double vx=ring[k]-cx,vy=ring[k+1]-cy,vz=ring[k+2]-cz,vl=Math.sqrt(vx*vx+vy*vy+vz*vz)+1e-6;
                double rim=Math.pow(1-Math.abs((nx3*vx+ny3*vy+nz2*vz)/vl),3);
                int lit=Colors.lerp(Colors.brighten(base,(float)(.45+.75*lambert)),0xffffffff,(float)Math.min(.75,rim*.6+Math.pow(lambert,12)*.7));
                shade[index]=Colors.withAlphaF(lit,alpha);
            }
        }
        for(int i=0;i<segs;i++)for(int j=0;j<sides;j++){
            int a=i*(sides+1)+j,b=(i+1)*(sides+1)+j,c=b+1,d=a+1;
            int aa=a*6,bb=b*6,cc=c*6,dd=d*6;
            quad(ring[aa],ring[aa+1],ring[aa+2],ring[bb],ring[bb+1],ring[bb+2],ring[cc],ring[cc+1],ring[cc+2],ring[dd],ring[dd+1],ring[dd+2],shade[a],shade[b],shade[c],shade[d]);
        }
    }
}
