package dev.montana.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** SDF-шрифт (Inter): чёткий при любом масштабе, поддерживает свечение. */
public final class Font {
    public static final Font MEDIUM = new Font("medium");
    public static final Font SEMIBOLD = new Font("semibold");
    public static final Font BOLD = new Font("bold");
    public static final Font ROUNDED = new Font("rounded");
    /** Display fonts for the menu clock and Hello (OFL, only digits and greeting letters baked). */
    public static final Font UNBOUNDED = new Font("unbounded"), CAVEAT = new Font("caveat"), PACIFICO = new Font("pacifico"), PIXEL = new Font("pixel"), MONO = new Font("mono");
    /** Kana/kanji baked for the menu texts only (Noto Sans JP, OFL); every font falls back to it for U+3000 and above. */
    private static final Font JP = new Font("jp", 0xA000);

    private final String name;
    private final Identifier tex;
    private boolean loaded, failed;
    private float em = 64, ascent, capHeight, atlasW, atlasH, glyphSpread;
    private final float[][] glyphs; // x,y,w,h,ox,oy,adv

    private Font(String name) { this(name, 0x2800); }
    private Font(String name, int range) {
        this.name = name;
        this.glyphs = new float[range][];
        this.tex = Identifier.of("montana", "textures/font/" + name + ".png");
    }

    private void ensure() {
        if (loaded || failed) return;
        try {
            var res = MinecraftClient.getInstance().getResourceManager().getResource(Identifier.of("montana", "sdf/" + name + ".json"));
            if (res.isEmpty()) { failed = true; return; }
            JsonObject o;
            try (Reader r = new InputStreamReader(res.get().getInputStream(), StandardCharsets.UTF_8)) {
                o = JsonParser.parseReader(r).getAsJsonObject();
            }
            em = o.get("size").getAsFloat();
            ascent = o.get("ascent").getAsFloat();
            atlasW = o.getAsJsonArray("atlas").get(0).getAsFloat();
            atlasH = o.getAsJsonArray("atlas").get(1).getAsFloat();
            float spread = o.get("spread").getAsFloat();glyphSpread=spread;
            JsonObject g = o.getAsJsonObject("glyphs");
            for (String k : g.keySet()) {
                int cp = Integer.parseInt(k);
                if (cp >= glyphs.length) continue;
                JsonObject q = g.getAsJsonObject(k);
                glyphs[cp] = new float[]{q.get("x").getAsFloat(), q.get("y").getAsFloat(), q.get("w").getAsFloat(), q.get("h").getAsFloat(),
                        q.get("ox").getAsFloat(), q.get("oy").getAsFloat(), q.get("adv").getAsFloat()};
            }
            float[] h = glyphs['H'];
            capHeight = h != null ? h[3] - 2 * spread : em * 0.72f;
            AbstractTexture t = MinecraftClient.getInstance().getTextureManager().getTexture(tex);
            t.setFilter(true, false);
            loaded = true;
        } catch (Exception e) {
            Montana.LOG.error("Font load failed: " + name, e);
            failed = true;
        }
    }

    private float[] glyph(char c) {
        float[] g = c < glyphs.length ? glyphs[c] : null;
        return g != null ? g : glyphs['?'];
    }

    private static boolean hasForeign(String s) { for (int i = 0; i < s.length(); i++) if (s.charAt(i) >= 0x3000) return true; return false; }

    /** Splits s into runs; U+3000+ runs use the JP atlas. Returns the advance. */
    private float runs(String s, float x, float y, float size, int color, float bold, float glow, float glowSize, boolean draw) {
        float cx = x;
        for (int i = 0, j; i < s.length(); i = j) {
            boolean f = s.charAt(i) >= 0x3000;
            for (j = i + 1; j < s.length() && (s.charAt(j) >= 0x3000) == f; j++);
            Font font = f ? JP : this; String run = s.substring(i, j);
            cx += draw ? font.draw(run, cx, y, size, color, bold, glow, glowSize) : font.width(run, size);
        }
        return cx - x;
    }

    public float width(String s, float size) {
        ensure();
        if (!loaded || s == null) return 0;
        if (this != JP && hasForeign(s)) return runs(s, 0, 0, size, 0, 0, 0, 0, false);
        float k = size / em, w = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] g = glyph(s.charAt(i));
            if (g != null) w += g[6];
        }
        return w * k;
    }

    /** Высота заглавных букв для размера size. */
    public float capHeight(float size) { ensure(); return capHeight * size / em; }

    /** y = верх строки. Возвращает ширину. */
    public float draw(String s, float x, float y, float size, int color) { return draw(s, x, y, size, color, 0f, 0f, 0f); }

    public float draw(String s, float x, float y, float size, int color, float bold, float glow, float glowSize) {
        ensure();
        if (!loaded || s == null || s.isEmpty()) return 0;
        if (this != JP && hasForeign(s)) return runs(s, x, y, size, color, bold, glow, glowSize, true);
        color = R2D.mul(color);
        if ((color >>> 24) < 3) return width(s, size);
        R2D.flushVanilla();
        float k = size / em;
        Matrix4f m = R2D.matrix();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        float cx = x;
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            float[] g = glyph(c);
            if (g == null) continue;
            if (c != ' ') {
                float x0 = cx + g[4] * k, y0 = y + g[5] * k, x1 = x0 + g[2] * k, y1 = y0 + g[3] * k;
                float u0 = g[0] / atlasW, v0 = g[1] / atlasH, u1 = (g[0] + g[2]) / atlasW, v1 = (g[1] + g[3]) / atlasH;
                b.vertex(m, x0, y0, 0).texture(u0, v0).color(color);
                b.vertex(m, x0, y1, 0).texture(u0, v1).color(color);
                b.vertex(m, x1, y1, 0).texture(u1, v1).color(color);
                b.vertex(m, x1, y0, 0).texture(u1, v0).color(color);
                n++;
            }
            cx += g[6] * k;
        }
        BuiltBuffer bb = b.endNullable();
        if (bb == null) return cx - x;
        RenderSystem.setShaderTexture(0, tex);
        ShaderProgram p = Shaders.use(Shaders.SDF);
        float soft = size < 9 ? 0.02f : 0f;
        Shaders.set(p, "SdfParams", bold, glow, glowSize, soft);
        R2D.state();
        BufferRenderer.drawWithGlobalProgram(bb);
        return cx - x;
    }

    /** SDF glyph quads in world space. The origin is in world coordinates and the
     * basis vectors are camera-facing; depth testing makes terrain occlude the text. */
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,0,0,0);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,shaderMode,shaderTime,shaderStrength,0);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength,float wetness) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,shaderMode,shaderTime,shaderStrength,wetness,0,1);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength,float wetness,int revealMode,float revealProgress) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,shaderMode,shaderTime,shaderStrength,wetness,revealMode,revealProgress,0,0,0);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength,float wetness,int revealMode,float revealProgress,float wordStart,float wordEnd,float wordStrength) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,shaderMode,shaderTime,shaderStrength,wetness,revealMode,revealProgress,wordStart,wordEnd,wordStrength,1f);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength,float wetness,int revealMode,float revealProgress,float wordStart,float wordEnd,float wordStrength,float rainSpeed) {
        drawWorld(text,x,y,z,size,left,right,glow,wave,phase,throughWalls,shaderMode,shaderTime,shaderStrength,wetness,revealMode,revealProgress,wordStart,wordEnd,wordStrength,rainSpeed,0xff9ed9ff);
    }
    public void drawWorld(String text,double x,double y,double z,float size,int left,int right,float glow,float wave,float phase,boolean throughWalls,int shaderMode,float shaderTime,float shaderStrength,float wetness,int revealMode,float revealProgress,float wordStart,float wordEnd,float wordStrength,float rainSpeed,int rainColor) {
        ensure(); if(!loaded || text==null || text.isBlank() || !Float.isFinite(size) || size<=0 || !Double.isFinite(x+y+z) || (x-W3D.cx)*W3D.fx+(y-W3D.cy)*W3D.fy+(z-W3D.cz)*W3D.fz<=.08) return;
        float k=size/em, cx=-width(text,size)/2f, baseline=-(ascent-capHeight/2f)*k;
        BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        for(int i=0;i<text.length();i++) {
            char c=text.charAt(i);float[] g=glyph(c);if(g==null)continue;
            float dy=wave*(float)Math.sin(phase+i*.5f);
            if(c!=' ') {
                float x0=cx+g[4]*k,y0=baseline+g[5]*k-dy,x1=x0+g[2]*k,y1=y0+g[3]*k;
                float u0=g[0]/atlasW,v0=g[1]/atlasH,u1=(g[0]+g[2])/atlasW,v1=(g[1]+g[3])/atlasH;
                int col=Colors.lerp(left,right,text.length()<2?0:(float)i/(text.length()-1));
                if(revealMode==5) col=Colors.mulAlpha(col,Math.max(0,Math.min(1,revealProgress*(text.length()+1)-i)));
                worldVertex(b,x,y,z,x0,y0,u0,v0,col);worldVertex(b,x,y,z,x0,y1,u0,v1,col);
                worldVertex(b,x,y,z,x1,y1,u1,v1,col);worldVertex(b,x,y,z,x1,y0,u1,v0,col);
            }
            cx+=g[6]*k;
        }
        BuiltBuffer bb=b.endNullable();if(bb==null)return;
        RenderSystem.setShaderTexture(0,tex);RenderSystem.setShaderColor(1f,1f,1f,1f);
        boolean lyricProgram=shaderMode!=0||wetness>0||revealMode>0||wordStrength>0;
        ShaderProgram program=Shaders.use(lyricProgram?Shaders.LYRIC:Shaders.SDF);Shaders.set(program,"SdfParams",0f,glow,.28f,0f);
        if(lyricProgram){
            Shaders.set(program,"LyricParams",shaderTime,shaderMode,shaderStrength,wetness);
            Shaders.set(program,"LyricOrigin",(float)(x-W3D.cx),(float)(y-W3D.cy),(float)(z-W3D.cz),1f/size);
            Shaders.set(program,"LyricRight",W3D.rx,W3D.ry,W3D.rz,0f);Shaders.set(program,"LyricUp",W3D.ux,W3D.uy,W3D.uz,0f);
            Shaders.set(program,"LyricReveal",Math.max(0,Math.min(1,revealProgress)),revealMode,width(text,size)/size,0f);
            Shaders.set(program,"LyricWord",wordStart,wordEnd,wordStrength,0f);Shaders.set(program,"LyricRain",rainSpeed,0f,0f,0f);Shaders.setColor(program,"LyricDropColor",rainColor);
        }
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.depthMask(false);
        // World labels always respect the depth buffer; the legacy flag is intentionally ignored.
        RenderSystem.enableDepthTest();
        BufferRenderer.drawWithGlobalProgram(bb);
        RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();
    }
    /** Text is a material on the ribbon, NOT a camera-facing label.
     * Cumulative distances survive pruning, so the texture never swims along old points.
     * Every glyph is clipped at each bend; both its baseline and top follow the recorded path.
     */
    public void drawRibbon(String label,double[] xs,double[] ys,double[] zs,double[] distances,int[] colors,int count,float height,float repeatScale){
        ensure();if(!loaded||label==null||label.isBlank()||count<2||height<=0||!Float.isFinite(height))return;
        String text=label.length()>48?label.substring(0,48):label;
        float min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY;
        for(int i=0;i<text.length();i++){float[] g=glyph(text.charAt(i));if(g!=null&&text.charAt(i)!=' '){min=Math.min(min,g[5]+glyphSpread);max=Math.max(max,g[5]+g[3]-glyphSpread);}}
        if(!Float.isFinite(min)||max-min<1)return;
        float k=height/(max-min),advance=width(text,em)*k;
        double period=Math.max(.03,advance*Math.max(1,Math.min(2,repeatScale))+height*.12);
        BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        double[] overlap=new double[2],point=new double[3];int quads=0;
        outer:for(int segment=0;segment<count-1;segment++){
            double a=distances[segment],end=distances[segment+1];if(end-a<1e-6)continue;
            if(!W3D.visibleSphere((xs[segment]+xs[segment+1])*.5,(ys[segment]+ys[segment+1])*.5+height*.5,(zs[segment]+zs[segment+1])*.5,Math.hypot(xs[segment+1]-xs[segment],zs[segment+1]-zs[segment])+height))continue;
            for(double cycle=dev.montana.fx.RibbonMath.cycleStart(a,period)-period;cycle<end;cycle+=period){
                double pen=cycle;
                for(int i=0;i<text.length();i++){
                    char ch=text.charAt(i);float[] g=glyph(ch);if(g==null)continue;
                    double left=pen+g[4]*k,right=left+g[2]*k;pen+=g[6]*k;
                    if(ch==' '||!dev.montana.fx.RibbonMath.clip(a,end,left,right,overlap))continue;
                    float bottom=height-(g[5]+g[3]-min)*k,top=height-(g[5]-min)*k;
                    float y0=Math.max(0,bottom),y1=Math.min(height,top);if(y1<=y0)continue;
                    float u0=(g[0]+(float)((overlap[0]-left)/(right-left))*g[2])/atlasW,u1=(g[0]+(float)((overlap[1]-left)/(right-left))*g[2])/atlasW;
                    float v0=(g[1]+(top-y0)/(top-bottom)*g[3])/atlasH,v1=(g[1]+(top-y1)/(top-bottom)*g[3])/atlasH;
                    int ca=Colors.lerp(colors[segment],colors[segment+1],(float)dev.montana.fx.RibbonMath.portion(a,end,overlap[0]));
                    int cb=Colors.lerp(colors[segment],colors[segment+1],(float)dev.montana.fx.RibbonMath.portion(a,end,overlap[1]));
                    ribbonVertex(b,xs,ys,zs,segment,a,end,overlap[0],y0,u0,v0,ca,point);
                    ribbonVertex(b,xs,ys,zs,segment,a,end,overlap[0],y1,u0,v1,ca,point);
                    ribbonVertex(b,xs,ys,zs,segment,a,end,overlap[1],y1,u1,v1,cb,point);
                    ribbonVertex(b,xs,ys,zs,segment,a,end,overlap[1],y0,u1,v0,cb,point);
                    if(++quads>=4096)break outer;
                }
            }
        }
        BuiltBuffer built=b.endNullable();if(built==null)return;
        RenderSystem.setShaderTexture(0,tex);RenderSystem.setShaderColor(1,1,1,1);
        try{
            var program=Shaders.use(Shaders.SDF);Shaders.set(program,"SdfParams",0f,0f,0f,0f);
            RenderSystem.enableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            BufferRenderer.drawWithGlobalProgram(built);
        }finally{W3D.restoreState();}
    }
    private static void ribbonVertex(BufferBuilder b,double[] xs,double[] ys,double[] zs,int i,double start,double end,double distance,float up,float u,float v,int color,double[] point){
        dev.montana.fx.RibbonMath.point(xs[i],ys[i],zs[i],xs[i+1],ys[i+1],zs[i+1],start,end,distance,up,point);
        b.vertex((float)(point[0]-W3D.cx),(float)(point[1]-W3D.cy),(float)(point[2]-W3D.cz)).texture(u,v).color(color);
    }

    /** Transparent procedural droplets on a camera-facing plane around the glyphs. */
    public void drawWorldGlass(String text,double x,double y,double z,float size,float wet,float time,float speed,boolean throughWalls){
        if(text==null||text.isBlank()||wet<=.001f||size<=0||Shaders.program(Shaders.LYRIC_GLASS)==null)return;
        double vx=W3D.cx-x,vy=W3D.cy-y,vz=W3D.cz-z,len=Math.sqrt(vx*vx+vy*vy+vz*vz);
        if(len>1e-6){x+=vx/len*.008;y+=vy/len*.008;z+=vz/len*.008;}
        float half=width(text,size)*.5f+size*.25f,hh=size*.8f;
        BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        worldVertex(b,x,y,z,-half,-hh,0,0,-1);worldVertex(b,x,y,z,-half,hh,0,1,-1);
        worldVertex(b,x,y,z,half,hh,1,1,-1);worldVertex(b,x,y,z,half,-hh,1,0,-1);
        RenderSystem.setShaderColor(1f,1f,1f,1f);ShaderProgram p=Shaders.use(Shaders.LYRIC_GLASS);
        Shaders.set(p,"LyricOrigin",(float)(x-W3D.cx),(float)(y-W3D.cy),(float)(z-W3D.cz),1f/size);
        Shaders.set(p,"LyricRight",W3D.rx,W3D.ry,W3D.rz,0f);Shaders.set(p,"LyricUp",W3D.ux,W3D.uy,W3D.uz,0f);
        Shaders.set(p,"GlassParams",time,speed,wet,0f);Shaders.set(p,"GlassBounds",half/size,hh/size,0f,0f);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.depthMask(false);
        // World overlays always respect the depth buffer; the legacy flag is intentionally ignored.
        RenderSystem.enableDepthTest();
        BufferRenderer.drawWithGlobalProgram(b.end());RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.enableCull();RenderSystem.disableBlend();
    }
    private static void worldVertex(BufferBuilder b,double x,double y,double z,float dx,float dy,float u,float v,int c) {
        b.vertex((float)(x-W3D.cx+W3D.rx*dx-W3D.ux*dy),(float)(y-W3D.cy+W3D.ry*dx-W3D.uy*dy),(float)(z-W3D.cz+W3D.rz*dx-W3D.uz*dy)).texture(u,v).color(c);
    }

    /** Текст, вертикально центрированный по заглавным буквам относительно cy. */
    public float drawMid(String s, float x, float cy, float size, int color) {
        ensure();
        return draw(s, x, cy - (ascent - capHeight / 2f) * size / em, size, color);
    }

    public float drawMidCentered(String s, float cx, float cy, float size, int color) {
        return drawMid(s, cx - width(s, size) / 2f, cy, size, color);
    }

    public float drawMidRight(String s, float right, float cy, float size, int color) {
        return drawMid(s, right - width(s, size), cy, size, color);
    }

    public float drawMidGlow(String s, float x, float cy, float size, int color, float glow) {
        ensure();
        return draw(s, x, cy - (ascent - capHeight / 2f) * size / em, size, color, 0f, glow, 0.25f);
    }

    public String trim(String s, float size, float maxW) {
        if (width(s, size) <= maxW) return s;
        int n = s.length();
        while (n > 0 && width(s.substring(0, n) + "…", size) > maxW) n--;
        return s.substring(0, n) + "…";
    }

    /** Trim from the start (keeps the end of the text visible, for input fields). */
    public String trimStart(String s, float size, float maxW) {
        if (width(s, size) <= maxW) return s;
        int i = 0;
        while (i < s.length() && width("…" + s.substring(i), size) > maxW) i++;
        return "…" + s.substring(i);
    }
}
