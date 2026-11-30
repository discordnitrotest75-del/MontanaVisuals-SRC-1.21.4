package dev.montana.gui;
import dev.montana.core.ConfigManager;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import net.minecraft.client.gui.screen.Screen;
/** Wallpaper controls exist only in the title menu, not the in-world module menu. */
public final class WallpaperScreen extends MiniScreen {
 private boolean importing;private String message="PNG · до 16 МБ · до 4096×4096";
 public WallpaperScreen(Screen parent){super("Обои меню",parent);}
 @Override protected float uiScale(){return client==null?1f:Math.min(1f,client.getWindow().getScaledHeight()/420f);}
 @Override protected void draw(float sw,float sh){
  float w=Math.min(480,sw-24),h=Math.min(380,sh-24),x=(sw-w)/2,y=(sh-h)/2;
  window(x,y,w,h,"Обои Minecraft",this::close);var t=ThemeModule.I;if(t==null)return;
  float row=y+56;
  for(String name:t.wallpaper.modes){final String choice=name;
   button((t.wallpaper.is(name)?"✓  ":"")+name,x+18,row,w-36,30,t.wallpaper.is(name),()->{t.wallpaper.set(choice);ConfigManager.saveState();});row+=38;
  }
  check(t.wallpaperMotion,"Движение обоев",x+18,row,w-36);row+=28;
  button(importing?"Выбор файла…":"Выбрать PNG из буфера пути",x+18,row,w-36,30,true,()->{
   if(importing)return;
   // Clipboard path avoids fragile native dialog/desktop dependencies in a running game.
   String value=client.keyboard.getClipboard().trim();if(value.startsWith("\"")&&value.endsWith("\"")&&value.length()>1)value=value.substring(1,value.length()-1);
   try{var source=java.nio.file.Path.of(value);dev.montana.util.WallpaperFiles.install(source,dev.montana.Montana.dir().resolve("wallpaper.png"));t.wallpaper.set("Свои PNG");ConfigManager.saveState();message="Обои установлены";}catch(Exception ex){message="Скопируй путь к PNG (не саму картинку)";}
  });row+=38;
  Font.MEDIUM.drawMid(Font.MEDIUM.trim(message,10,w-36),x+18,row+6,10,0xffb4c7dc);row+=24;
  button("Открыть папку обоев",x+18,row,w-36,28,false,()->{
   try{var dir=dev.montana.Montana.dir();java.nio.file.Files.createDirectories(dir);net.minecraft.util.Util.getOperatingSystem().open(dir.toFile());}catch(Exception ex){dev.montana.Montana.LOG.warn("Wallpaper folder",ex);}
  });
 }
 @Override public void close(){ConfigManager.saveState();super.close();}
}
