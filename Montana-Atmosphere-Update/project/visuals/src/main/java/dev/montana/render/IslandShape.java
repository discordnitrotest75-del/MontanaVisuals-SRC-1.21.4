package dev.montana.render;

import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

/** One draw of the island body (shaders/core/island.fsh): island + two satellites melted together, rim, shadow, glow, comets. */
public final class IslandShape {
 /** Centres and half sizes in R2D units; satellites with lw/rw <= 0 are left out. */
 public static final class Spec{
  public float mx,my,mw,mh,mr,lx,ly,lw,lh,rx,ry,rw,rh,melt=10,glow,sweep,sweepHead;
  public int glowColor=0xffffff;
 }
 private static boolean broken;
 private IslandShape(){}

 public static void draw(Spec s){
  if(s.mw<=0||s.mh<=0)return;
  if(broken||Shaders.program(Shaders.ISLAND)==null){broken=true;plain(s);return;}
  float m=48,x0=s.mx-s.mw,x1=s.mx+s.mw,y0=s.my-s.mh-m,y1=s.my+Math.max(s.mh,Math.max(s.lh,s.rh))+m;
  if(s.lw>0)x0=Math.min(x0,s.lx-s.lw);if(s.rw>0)x1=Math.max(x1,s.rx+s.rw);x0-=m;x1+=m;
  R2D.flushVanilla();R2D.state();
  var mat=R2D.matrix();var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
  b.vertex(mat,x0,y0,0).texture(x0,y0).color(-1);b.vertex(mat,x0,y1,0).texture(x0,y1).color(-1);
  b.vertex(mat,x1,y1,0).texture(x1,y1).color(-1);b.vertex(mat,x1,y0,0).texture(x1,y0).color(-1);
  var p=Shaders.use(Shaders.ISLAND);
  Shaders.set(p,"ColorModulator",1,1,1,Math.max(0,R2D.alpha));
  Shaders.set(p,"Main",s.mx,s.my,s.mw,s.mh);
  Shaders.set(p,"Left",s.lx,s.ly,s.lw,s.lh);
  Shaders.set(p,"Right",s.rx,s.ry,s.rw,s.rh);
  Shaders.set(p,"Radii",s.mr,Math.min(s.lh,s.mr),Math.min(s.rh,s.mr),s.melt);
  Shaders.set(p,"Fill",.063f,.067f,.086f,fillAlpha());
  Shaders.set(p,"Glow",Colors.r(s.glowColor|0xff000000),Colors.g(s.glowColor|0xff000000),Colors.b(s.glowColor|0xff000000),Math.min(1,s.glow));
  Shaders.set(p,"Fx",13,.32f,9,3);
  Shaders.set(p,"Sweep",s.sweepHead,.16f,.85f/R2D.unit(),Math.min(1,s.sweep));
  BufferRenderer.drawWithGlobalProgram(b.end());
 }
 /** Body opacity: follows "Непрозрачность HUD" (about 65 % at the default 0.85), never a solid black slab. */
 static float fillAlpha(){var t=dev.montana.modules.ThemeModule.I;float o=t==null?.85f:t.hudOpacity.f();return Math.min(.92f,.36f+.34f*o);}
 /** Shader-less fallback: separate plates, no melt. */
 private static void plain(Spec s){
  int c=Colors.withAlphaF(0x101116,fillAlpha());
  R2D.rect(s.mx-s.mw,s.my-s.mh,s.mw*2,s.mh*2,s.mr,c);
  if(s.lw>0)R2D.rect(s.lx-s.lw,s.ly-s.lh,s.lw*2,s.lh*2,Math.min(s.lh,s.mr),c);
  if(s.rw>0)R2D.rect(s.rx-s.rw,s.ry-s.rh,s.rw*2,s.rh*2,Math.min(s.rh,s.mr),c);
 }
}
