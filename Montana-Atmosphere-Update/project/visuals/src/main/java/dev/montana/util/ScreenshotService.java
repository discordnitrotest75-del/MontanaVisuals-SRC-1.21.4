package dev.montana.util;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;
import java.io.File;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
/** One GPU read, bounded single capture, PNG/clipboard work off the render thread. */
public final class ScreenshotService {
 private static final AtomicBoolean BUSY=new AtomicBoolean();
 private static final ExecutorService WORKER=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Montana screenshot writer");t.setDaemon(true);return t;});
 private static final DateTimeFormatter NAME=DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");
 private ScreenshotService(){}
 private static void say(Consumer<Text> done,String message){MinecraftClient.getInstance().execute(()->done.accept(Text.literal(message)));}
 public static void capture(File gameDir,String requested,Framebuffer framebuffer,Consumer<Text> done){
  if(!RenderSystem.isOnRenderThread()){RenderSystem.recordRenderCall(()->capture(gameDir,requested,framebuffer,done));return;}
  if(!BUSY.compareAndSet(false,true)){say(done,"Montana: предыдущий скриншот ещё сохраняется");return;}
  final NativeImage image;
  try{image=ScreenshotRecorder.takeScreenshot(framebuffer);}catch(Exception e){BUSY.set(false);say(done,"Montana: не удалось получить скриншот");return;}
  try{WORKER.execute(()->{
   try{
    Path folder=gameDir.toPath().resolve("screenshots");Files.createDirectories(folder);
    String base=requested==null?NAME.format(LocalDateTime.now()):Path.of(requested).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]","_");
    if(base.endsWith(".png"))base=base.substring(0,base.length()-4);if(base.isBlank())base="screenshot";
    Path file=null;for(int i=0;i<10000;i++){Path candidate=folder.resolve(base+(i==0?"":"_"+i)+".png");try{Files.createFile(candidate);file=candidate;break;}catch(FileAlreadyExistsException occupied){}}
    if(file==null)throw new java.io.IOException("Too many screenshot name collisions");
    try(image){image.writeTo(file);}catch(Exception e){Files.deleteIfExists(file);throw e;}
    boolean copied=false;try{copied=ImageClipboard.copy(file);}catch(Exception e){dev.montana.Montana.LOG.debug("Screenshot saved; desktop clipboard unavailable",e);}
    say(done,"Montana: "+file.getFileName()+(copied?" · скопирован в буфер обмена":" · сохранён; буфер обмена сейчас недоступен"));
   }catch(Exception e){image.close();dev.montana.Montana.LOG.warn("Screenshot failed",e);say(done,"Montana: ошибка сохранения скриншота");}
   finally{BUSY.set(false);}
  });}catch(RejectedExecutionException e){image.close();BUSY.set(false);say(done,"Montana: обработчик скриншотов недоступен");}
 }
}
