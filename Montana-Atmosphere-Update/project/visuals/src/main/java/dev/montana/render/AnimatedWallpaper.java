package dev.montana.render;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
/**
 * Menu wallpaper, always alive: the bundled snowfall video («Стандартные») or the user's own PNG/JPG/GIF, which drifts
 * slowly. Weak settings get the light variant (half the video frames), never a frozen picture. Photos get an auto dark tint.
 */
public final class AnimatedWallpaper {
 public static final String STANDARD="Стандартные",CUSTOM_MODE="Свой файл";
 private static final float LOOP=120f;
 private static float clock;private static long last=System.nanoTime();
 private AnimatedWallpaper(){}
 /** Seconds of wallpaper time: pauses while the window is unfocused, follows the speed setting, wraps seamlessly every LOOP. */
 public static float clock(){
  long now=System.nanoTime();float dt=Math.min(.1f,(now-last)/1e9f);last=now;
  var t=ThemeModule.I;
  if(MinecraftClient.getInstance().isWindowFocused())clock=(clock+dt*(t==null?1:t.wallpaperSpeed.f()))%LOOP;
  return clock;
 }
 private static boolean lite(){var t=ThemeModule.I;return t!=null&&!t.menuMotion();}
 public static boolean draw(DrawContext ctx,float w,float h){
  if(h<=0)return false;var theme=ThemeModule.I;
  float time=clock();
  boolean own=theme!=null&&theme.wallpaper.is(CUSTOM_MODE)&&CustomWallpaper.ready();
  int video=own?-1:VideoWallpaper.texture(time,lite());
  if((!own&&video<0)||Shaders.program(Shaders.LANDSCAPE)==null)return false;
  RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.disableBlend();
  try{
   var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);var m=ctx.getMatrices().peek().getPositionMatrix();
   b.vertex(m,0,0,0).texture(0,0).color(-1);b.vertex(m,0,h,0).texture(0,1).color(-1);b.vertex(m,w,h,0).texture(1,1).color(-1);b.vertex(m,w,0,0).texture(1,0).color(-1);
   if(video>=0)RenderSystem.setShaderTexture(0,video);else CustomWallpaper.bind(time,true);
   var p=Shaders.use(Shaders.LANDSCAPE);
   Shaders.set(p,"SceneParams",time,w/h,video>=0?VideoWallpaper.aspect():CustomWallpaper.aspect(),video>=0?0:1);
   Shaders.set(p,"TintParams",1,0,theme==null?0:theme.wallpaperBlur.f(),0);
   BufferRenderer.drawWithGlobalProgram(b.end());return true;
  }finally{RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.enableCull();RenderSystem.enableDepthTest();}
 }
}
