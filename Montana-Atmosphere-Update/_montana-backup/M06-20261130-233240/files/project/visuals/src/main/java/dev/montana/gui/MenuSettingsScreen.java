package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.core.ConfigManager;
import dev.montana.core.ModeSetting;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import dev.montana.util.WallpaperFiles;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Solid black settings panel of the title menu: slides in from the right over the live menu, tabs Wallpaper / Time / Fonts / Animations / Language. */
public final class MenuSettingsScreen extends MiniScreen {
 private static final String[] TABS={"tab.wallpaper","tab.time","tab.fonts","tab.anim","tab.lang"};
 private static int tab;
 private float shown,tabAnim;private boolean closing;private String message,city;

 public MenuSettingsScreen(Screen parent){super("Montana",parent);}
 @Override protected float uiScale(){return 1f;}
 @Override protected int dim(){return 0x5a03060c;}
 @Override protected float openAnim(){return Anim.bezier(.22f,1f,.36f,1f,shown);}
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  if(parent!=null)parent.render(ctx,-10000,-10000,delta);
  shown=Anim.to(shown,closing?0:1,closing?16:10);
  super.render(ctx,mouseX,mouseY,delta);
  if(closing&&shown<.02f&&client!=null)client.setScreen(parent);
 }
 @Override protected void draw(float sw,float sh){
  var t=ThemeModule.I;if(t==null)return;
  float a=openAnim(),pw=Math.min(470,sw-32),ph=Math.min(sh-76,330),x=sw-pw-16+48*(1-a),y=60;
  R2D.shadow(x,y+8,pw,ph,16,30,0xa0000000);
  R2D.rect(x,y,pw,ph,16,0xff000000);R2D.outline(x,y,pw,ph,16,1,0x1effffff);
  Font.BOLD.drawMid(MenuText.t("settings"),x+20,y+24,14,TEXT);
  button(MenuText.t("done"),x+pw-78,y+12,62,24,true,this::close);
  float tx=x+16;
  for(int i=0;i<TABS.length;i++){
   String label=MenuText.t(TABS[i]);float tw=Font.SEMIBOLD.width(label,10.5f)+22;final int index=i;boolean on=tab==i;
   glowRect(tx,y+46,tw,24,8,on,hover(tx,y+46,tw,24));
   Font.SEMIBOLD.drawMidCentered(label,tx+tw/2,y+58,10.5f,on?TEXT:TEXT2);
   click(tx,y+46,tw,24,()->{if(tab!=index){tab=index;tabAnim=0;city=null;dev.montana.util.Sounds.play("ui_click",1);}});
   tx+=tw+4;
  }
  R2D.rect(x+16,y+78,pw-32,1,0,0x18ffffff);
  tabAnim=Anim.to(tabAnim,1,12);
  float old=R2D.alpha;R2D.alpha=old*tabAnim;
  float cx=x+20,cy=y+92+8*(1-tabAnim),cw=pw-40;
  switch(tab){
   case 0->wallpaper(t,cx,cy,cw);
   case 1->time(t,cx,cy,cw);
   case 2->fonts(t,cx,cy,cw);
   case 3->animations(t,cx,cy,cw);
   default->language(t,cx,cy,cw);
  }
  R2D.alpha=old;
 }
 private void wallpaper(ThemeModule t,float x,float y,float w){
  String[] modes=t.wallpaper.modes,labels=new String[modes.length];for(int i=0;i<modes.length;i++)labels[i]=MenuText.t("wp."+modes[i]);
  y+=segment(null,labels,t.wallpaper,x,y,w);
  y+=check(t.wallpaperMotion,MenuText.t("wp.motion"),x,y,w)+4;
  y+=slider(t.wallpaperDim,MenuText.t("wp.dim"),x,y,w)+6;
  button(MenuText.t("wp.import"),x,y,w,28,true,()->{
   // A pasted path avoids native file dialogs, which are fragile inside a running game.
   String value=client.keyboard.getClipboard().trim();if(value.length()>1&&value.startsWith("\"")&&value.endsWith("\""))value=value.substring(1,value.length()-1);
   try{WallpaperFiles.install(Path.of(value),Montana.dir());t.wallpaper.set(AnimatedWallpaper.CUSTOM_MODE);save();message=MenuText.t("wp.ok");}
   catch(InvalidPathException ex){message=MenuText.t("wp.badpath");}
   catch(Exception ex){message=ex.getMessage()==null?MenuText.t("wp.badpath"):ex.getMessage();}
  });y+=36;
  Font.MEDIUM.drawMid(Font.MEDIUM.trim(message==null?MenuText.t("wp.hint"):message,10,w),x,y+6,10,0xffb4c7dc);y+=22;
  button(MenuText.t("wp.folder"),x,y,w,26,false,()->{try{Files.createDirectories(Montana.dir());net.minecraft.util.Util.getOperatingSystem().open(Montana.dir().toFile());}catch(Exception ex){Montana.LOG.warn("Wallpaper folder",ex);}});
 }
 private void time(ThemeModule t,float x,float y,float w){
  Font.MEDIUM.drawMid(MenuText.t("time.zone").toUpperCase(MenuText.locale()),x,y+9,9.5f,TEXT2);
  float bw=150,bx=x+w-bw;
  glowRect(bx,y+1,bw,18,5,false,hover(bx,y,bw,20));
  Font.MEDIUM.drawMidCentered(MenuText.zoneName(t.timeZone.index()),bx+bw/2,y+10,10,TEXT);
  Icons.draw("chevron-left",bx+10,y+10,9,TEXT2);Icons.draw("chevron-right",bx+bw-10,y+10,9,TEXT2);
  click(bx,y,bw/2,20,()->{t.timeZone.cycle(-1);save();});click(bx+bw/2,y,bw/2,20,()->{t.timeZone.cycle(1);save();});
  y+=28;
  y+=check(t.clock24,MenuText.t("time.24"),x,y,w)+8;
  Font.MEDIUM.drawMid(MenuText.t("time.city").toUpperCase(MenuText.locale()),x,y+6,9.5f,TEXT2);y+=16;
  boolean edit=city!=null;String value=edit?city+((System.currentTimeMillis()/500&1)==0?"_":" "):t.weatherCity.get();
  glowRect(x,y,w,28,8,edit,!edit&&hover(x,y,w,28));
  Font.MEDIUM.drawMid(Font.MEDIUM.trimStart(value.isEmpty()?"—":value,11,w-20),x+10,y+14,11,TEXT);
  click(x,y,w,28,()->city=t.weatherCity.get());y+=34;
  Font.MEDIUM.drawMid(Font.MEDIUM.trim(edit?MenuText.t("time.edit"):LockWeather.display(t.weatherCity.get()),10,w),x,y+6,10,0xffb4c7dc);
 }
 private void fonts(ThemeModule t,float x,float y,float w){
  y+=segment(MenuText.t("font.clock"),t.clockFont.modes,t.clockFont,x,y,w);
  MenuText.font(t.clockFont.get()).drawMidCentered(MenuText.clock(MenuText.now()),x+w/2,y+26,40,TEXT);y+=62;
  y+=segment(MenuText.t("font.hello"),t.helloFont.modes,t.helloFont,x,y,w);
  MenuText.font(t.helloFont.get()).drawMidCentered(MenuText.HELLO[MenuText.lang()],x+w/2,y+24,32,TEXT);
 }
 private void animations(ThemeModule t,float x,float y,float w){
  String[] modes=t.animations.modes,labels=new String[modes.length];for(int i=0;i<modes.length;i++)labels[i]=MenuText.t("anim."+modes[i]);
  y+=segment(MenuText.t("anim.level"),labels,t.animations,x,y,w);
  y+=slider(t.speed,MenuText.t("anim.speed"),x,y,w)+6;
  y+=check(t.hello,MenuText.t("anim.hello"),x,y,w);
  y+=check(t.helloSound,MenuText.t("anim.helloSound"),x,y,w);
  check(t.menuSnow,MenuText.t("anim.snow"),x,y,w);
 }
 private void language(ThemeModule t,float x,float y,float w){
  Font.MEDIUM.drawMid(MenuText.t("lang.note"),x,y+6,10.5f,TEXT2);y+=20;
  String[] names={"Русский","English","日本語"};
  for(int i=0;i<names.length;i++){final int index=i;boolean on=t.menuLanguage.index()==i;
   glowRect(x,y,w,32,9,on,hover(x,y,w,32));
   Font.SEMIBOLD.drawMid(names[i],x+14,y+16,12,TEXT);Font.MEDIUM.drawMidRight(MenuText.CODES[i]+"  ·  "+MenuText.HELLO[i],x+w-14,y+16,11,TEXT2);
   click(x,y,w,32,()->{setLanguage(index);dev.montana.util.Sounds.play("ui_click",1);});y+=38;
  }
  button(MenuText.t("lang.replay"),x,y+4,w,28,false,()->{save();client.setScreen(new MontanaLockScreen(true));});
 }
 static void setLanguage(int index){var t=ThemeModule.I;if(t==null||t.menuLanguage.index()==index)return;t.menuLanguage.setIndex(index);LockWeather.invalidate();save();}
 /** Segmented control bound to a mode setting; labels are the visible names of its modes. Returns the height used. */
 private float segment(String title,String[] labels,ModeSetting s,float x,float y,float w){
  float top=y;
  if(title!=null){Font.MEDIUM.drawMid(title.toUpperCase(MenuText.locale()),x,y+6,9.5f,TEXT2);y+=16;}
  R2D.rect(x,y,w,28,9,0xff101114);
  float cw=w/labels.length;
  for(int i=0;i<labels.length;i++){final int index=i;float bx=x+i*cw;boolean on=s.index()==i;
   if(on||hover(bx,y,cw,28))glowRect(bx+2,y+2,cw-4,24,7,on,!on);
   Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(labels[i],10,cw-8),bx+cw/2,y+14,10,on?TEXT:TEXT2);
   click(bx,y,cw,28,()->{s.setIndex(index);save();dev.montana.util.Sounds.play("ui_click",1);});
  }
  return y+36-top;
 }
 /** Flat chip: white glow when hovered, light fill when selected. */
 private static void glowRect(float x,float y,float w,float h,float r,boolean on,boolean hover){
  if(hover)R2D.shadow(x,y,w,h,r,12,0x2affffff);
  R2D.rect(x,y,w,h,r,on?0x33ffffff:hover?0x1cffffff:0x0affffff);
  R2D.outline(x,y,w,h,r,1,on||hover?0x40ffffff:0x14ffffff);
 }
 @Override protected void button(String label,float x,float y,float w,float h,boolean primary,Runnable r){
  boolean hv=hover(x,y,w,h);glowRect(x,y,w,h,8,primary,hv);
  Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(label,10.5f,w-12),x+w/2,y+h/2,10.5f,hv||primary?TEXT:0xffd4d9e0);click(x,y,w,h,()->{dev.montana.util.Sounds.play("ui_click",1);r.run();});
 }
 private static void save(){ConfigManager.saveState();}
 @Override public boolean charTyped(char c,int mods){if(city!=null){if(!Character.isISOControl(c)&&city.length()<80)city+=c;return true;}return super.charTyped(c,mods);}
 @Override public boolean keyPressed(int key,int scan,int mods){
  if(city!=null){
   if(key==GLFW.GLFW_KEY_BACKSPACE&&!city.isEmpty())city=city.substring(0,city.length()-1);
   else if(key==GLFW.GLFW_KEY_ESCAPE)city=null;
   else if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){ThemeModule.I.weatherCity.set(city.trim());save();LockWeather.invalidate();city=null;}
   return true;
  }
  if(key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_LEFT){tab=Math.floorMod(tab+(key==GLFW.GLFW_KEY_RIGHT?1:-1),TABS.length);tabAnim=0;return true;}
  return super.keyPressed(key,scan,mods);
 }
 @Override public void close(){if(!closing){closing=true;save();dev.montana.util.Sounds.play("ui_close",1);}}
}
