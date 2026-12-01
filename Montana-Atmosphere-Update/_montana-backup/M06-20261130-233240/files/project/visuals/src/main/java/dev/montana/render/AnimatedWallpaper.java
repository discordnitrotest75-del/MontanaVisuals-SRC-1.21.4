package dev.montana.render;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
/** Menu wallpaper: the bundled snowfall video (default), procedural dark fog, the snowy village, or the user's own PNG/JPG/GIF; photos get an auto dark tint. */
public final class AnimatedWallpaper {
 public static final String SNOW="Снегопад",DARK="Тёмная дымка",WINTER_MODE="Зимняя деревня",CUSTOM_MODE="Свой файл";
 private static final Identifier WINTER=Identifier.of("montana","textures/gui/winter.png");
 private static final float LOOP=120f,STILL=18f;
 private static float clock=STILL;private static long last=System.nanoTime();
 private AnimatedWallpaper(){}
 /** Seconds of wallpaper time: runs only while the window is focused and motion is allowed, wraps seamlessly every LOOP. */
 public static float clock(){
  long now=System.nanoTime();float dt=Math.min(.1f,(now-last)/1e9f);last=now;
  if(animated()&&MinecraftClient.getInstance().isWindowFocused())clock=(clock+dt)%LOOP;
  return clock;
 }
 public static boolean animated(){var t=ThemeModule.I;return t==null||t.menuMotion();}
 public static boolean draw(DrawContext ctx,float w,float h){
  if(h<=0)return false;var theme=ThemeModule.I;
  float time=clock(),dim=theme==null?0:theme.wallpaperDim.f();
  boolean own=theme!=null&&theme.wallpaper.is(CUSTOM_MODE)&&CustomWallpaper.ready();
  int video=!own&&(theme==null||theme.wallpaper.is(SNOW))?VideoWallpaper.texture(time,animated()):-1;
  boolean fog=!own&&video<0&&(theme==null||!theme.wallpaper.is(WINTER_MODE));
  var shader=fog?Shaders.FOG:Shaders.LANDSCAPE;if(Shaders.program(shader)==null)return false;
  RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.disableBlend();
  try{
   var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);var m=ctx.getMatrices().peek().getPositionMatrix();
   b.vertex(m,0,0,0).texture(0,0).color(-1);b.vertex(m,0,h,0).texture(0,1).color(-1);b.vertex(m,w,h,0).texture(1,1).color(-1);b.vertex(m,w,0,0).texture(1,0).color(-1);
   if(fog){
    var p=Shaders.use(shader);Shaders.set(p,"FogParams",animated()?time:STILL,w/h,theme==null||theme.animations.is("Высокая")?1:0,dim);
   }else{
    boolean motion=video<0&&theme!=null&&theme.wallpaperMotion.on()&&animated();
    if(video>=0)RenderSystem.setShaderTexture(0,video);else if(own)CustomWallpaper.bind(Montana.time(),animated());else RenderSystem.setShaderTexture(0,WINTER);
    var p=Shaders.use(shader);Shaders.set(p,"SceneParams",motion?Montana.time():0,w/h,video>=0?VideoWallpaper.aspect():own?CustomWallpaper.aspect():16f/9f,motion?1:0);
    Shaders.set(p,"TintParams",own||video>=0?1:0,dim,0,0);
   }
   BufferRenderer.drawWithGlobalProgram(b.end());return true;
  }finally{RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.enableCull();RenderSystem.enableDepthTest();}
 }
}
