package dev.montana.render;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import dev.montana.util.WallpaperFiles;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;
/** The user's montana/wallpaper.(png|jpg|gif). Decoding runs on a daemon thread; GIF frames live in memory capped at {@link #BUDGET} bytes. */
public final class CustomWallpaper {
 private static final Identifier ID=Identifier.of("montana","dynamic/custom_wallpaper");
 static final long BUDGET=48L<<20;
 private record Frames(Path file,long stamp,NativeImage[] images,int[] ends){}
 private static final AtomicReference<Frames> PENDING=new AtomicReference<>();
 private static long checked,stamp=Long.MIN_VALUE;private static Path file;private static volatile boolean loading;
 private static NativeImageBackedTexture texture;private static NativeImage[] frames;private static int[] ends;private static int shown;
 private static float aspect=16f/9f;
 private CustomWallpaper(){}
 public static float aspect(){return aspect;}
 /** True once a texture is uploaded; polls the folder once a second and reloads on change. */
 public static boolean ready(){
  install(PENDING.getAndSet(null));
  long now=System.currentTimeMillis();
  if(now>=checked&&!loading){checked=now+1000;
   Path found=WallpaperFiles.current(Montana.dir());long s=found==null?Long.MIN_VALUE:stampOf(found);
   if(found==null){if(texture!=null)release();file=null;stamp=Long.MIN_VALUE;}
   else if(!found.equals(file)||s!=stamp){file=found;stamp=s;loading=true;Path f=found;long st=s;
    Thread t=new Thread(()->{try{PENDING.set(decode(f,st));}catch(Throwable e){Montana.LOG.warn("Cannot load custom wallpaper {}",f,e);}finally{loading=false;}},"Montana wallpaper decode");
    t.setDaemon(true);t.start();}
  }
  return texture!=null;
 }
 private static long stampOf(Path p){try{return Files.getLastModifiedTime(p).toMillis()*31+Files.size(p);}catch(Exception e){return Long.MIN_VALUE;}}
 /** Bind the frame for this moment; a still frame when motion is off. */
 public static void bind(float seconds,boolean animate){
  int i=0;
  if(animate&&frames.length>1){int ms=(int)((long)(seconds*1000)%ends[ends.length-1]);while(i<ends.length-1&&ms>=ends[i])i++;}
  if(i!=shown){texture.bindTexture();frames[i].upload(0,0,0,false);shown=i;}
  RenderSystem.setShaderTexture(0,ID);
 }
 private static void install(Frames f){
  if(f==null)return;
  if(!f.file().equals(file)||f.stamp()!=stamp){for(var img:f.images())img.close();return;}
  release();frames=f.images();ends=f.ends();shown=0;aspect=(float)frames[0].getWidth()/frames[0].getHeight();
  texture=new NativeImageBackedTexture(frames[0]);texture.setFilter(true,false);
  MinecraftClient.getInstance().getTextureManager().registerTexture(ID,texture);
 }
 private static void release(){
  if(texture==null)return;
  MinecraftClient.getInstance().getTextureManager().destroyTexture(ID);// closes frames[0]
  for(int i=1;i<frames.length;i++)frames[i].close();
  texture=null;frames=null;ends=null;
 }
 private static Frames decode(Path f,long st)throws Exception{
  String name=f.getFileName().toString();
  if(name.endsWith(".png")){
   WallpaperFiles.validate(f);
   try(InputStream in=Files.newInputStream(f)){return new Frames(f,st,new NativeImage[]{NativeImage.read(in)},new int[]{1});}
  }
  if(name.endsWith(".gif")){
   var gif=GifFrames.read(f,BUDGET);NativeImage[] out=new NativeImage[gif.images().length];
   for(int i=0;i<out.length;i++)out[i]=toNative(gif.images()[i]);
   return new Frames(f,st,out,gif.ends());
  }
  BufferedImage img=javax.imageio.ImageIO.read(f.toFile());
  if(img==null)throw new java.io.IOException("Unsupported image");
  img=GifFrames.fit(img,4096,4096);
  return new Frames(f,st,new NativeImage[]{toNative(img)},new int[]{1});
 }
 private static NativeImage toNative(BufferedImage src){
  int w=src.getWidth(),h=src.getHeight();int[] px=src.getRGB(0,0,w,h,null,0,w);
  NativeImage img=new NativeImage(w,h,false);
  for(int y=0;y<h;y++)for(int x=0;x<w;x++)img.setColorArgb(x,y,px[y*w+x]|0xff000000);
  return img;
 }
}
