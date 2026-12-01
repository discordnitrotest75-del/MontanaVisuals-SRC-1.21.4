package dev.montana.render;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import java.nio.file.*;
import java.io.*;
/** Bundled Minecraft-style snowy village and an optional local custom PNG. */
public final class AnimatedWallpaper {
 private static final Identifier WINTER=Identifier.of("montana","textures/gui/winter.png");
 private static final Identifier CUSTOM=Identifier.of("montana","dynamic/custom_wallpaper");
 private static long checked,lastModified=Long.MIN_VALUE,lastSize=-1;private static boolean loaded;private static float customAspect=16f/9f;
 private AnimatedWallpaper(){}
 private static boolean custom(){
  long now=System.currentTimeMillis();if(now<checked)return loaded;checked=now+1000;
  Path path=Montana.dir().resolve("wallpaper.png");
  try{
   if(!Files.isRegularFile(path)){if(loaded)MinecraftClient.getInstance().getTextureManager().destroyTexture(CUSTOM);loaded=false;lastModified=Long.MIN_VALUE;lastSize=-1;return false;}
   long stamp=Files.getLastModifiedTime(path).toMillis(),size=Files.size(path);if(stamp==lastModified&&size==lastSize)return loaded;
   lastModified=stamp;lastSize=size;
   if(loaded){MinecraftClient.getInstance().getTextureManager().destroyTexture(CUSTOM);loaded=false;}
   if(size>16L*1024*1024||size<24)throw new IOException("PNG must be under 16 MiB");
   try(DataInputStream in=new DataInputStream(Files.newInputStream(path))){
    if(in.readLong()!=0x89504e470d0a1a0aL||in.readInt()!=13||in.readInt()!=0x49484452)throw new IOException("Not a PNG");
    int width=in.readInt(),height=in.readInt();if(width<1||height<1||width>4096||height>4096)throw new IOException("Image exceeds 4096x4096");
   }
   try(InputStream in=Files.newInputStream(path)){
    NativeImage img=NativeImage.read(in);customAspect=(float)img.getWidth()/img.getHeight();
    var texture=new NativeImageBackedTexture(img);MinecraftClient.getInstance().getTextureManager().registerTexture(CUSTOM,texture);texture.setFilter(true,false);loaded=true;
   }
  }catch(Exception ex){Montana.LOG.warn("Cannot load montana/wallpaper.png; using default wallpaper",ex);loaded=false;}
  return loaded;
 }
 public static boolean draw(DrawContext ctx,float w,float h){
  if(h<=0)return false;var theme=ThemeModule.I;
  boolean own=theme!=null&&theme.wallpaper.is("Свои PNG")&&custom();
  var shader=Shaders.LANDSCAPE;if(Shaders.program(shader)==null)return false;
  RenderSystem.disableDepthTest();RenderSystem.disableCull();RenderSystem.disableBlend();
  try{
   var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);var m=ctx.getMatrices().peek().getPositionMatrix();
   b.vertex(m,0,0,0).texture(0,0).color(-1);b.vertex(m,0,h,0).texture(0,1).color(-1);b.vertex(m,w,h,0).texture(1,1).color(-1);b.vertex(m,w,0,0).texture(1,0).color(-1);
   Identifier background=own?CUSTOM:WINTER;
   boolean motion=theme!=null&&theme.wallpaperMotion.on();
   RenderSystem.setShaderTexture(0,background);
   var p=Shaders.use(shader);Shaders.set(p,"SceneParams",motion?Montana.time():0,w/h,own?customAspect:16f/9f,motion?1:0);
   BufferRenderer.drawWithGlobalProgram(b.end());return true;
  }finally{RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.enableCull();RenderSystem.enableDepthTest();}
 }
}
