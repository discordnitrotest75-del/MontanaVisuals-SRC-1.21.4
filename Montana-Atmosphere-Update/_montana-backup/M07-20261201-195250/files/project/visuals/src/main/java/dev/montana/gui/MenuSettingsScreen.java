package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.core.ModuleManager;
import dev.montana.hud.DynamicIsland;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import dev.montana.util.Sounds;
import dev.montana.util.WallpaperFiles;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Solid black settings panel of the title menu: slides in from the right over the live menu; six tabs. */
public final class MenuSettingsScreen extends MenuPanel {
 private static final String[] TABS={"tab.wallpaper","tab.time","tab.fonts","tab.anim","tab.look","tab.lang"};
 private static int tab;
 private float shown,tabAnim,height=-1;private boolean closing;private String message,city;

 public MenuSettingsScreen(Screen parent){super(parent);}
 @Override protected float uiScale(){return 1f;}
 @Override protected int dim(){return 0x5a000000;}
 @Override protected float openAnim(){return Anim.bezier(.22f,1f,.36f,1f,shown);}
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  if(parent!=null)parent.render(ctx,-10000,-10000,delta);
  shown=Anim.to(shown,closing?0:1,closing?16:10);
  super.render(ctx,mouseX,mouseY,delta);
  if(closing&&shown<.02f&&client!=null)client.setScreen(parent);
 }
 @Override protected void draw(float sw,float sh){
  var t=ThemeModule.I;if(t==null)return;
  float a=openAnim(),pw=Math.min(500,sw-32),ph=Math.min(sh-76,height<0?372:height),x=sw-pw-16+48*(1-a),y=60;
  R2D.shadow(x,y+8,pw,ph,16,30,0xa0000000);
  R2D.rect(x,y,pw,ph,16,0xff000000);R2D.outline(x,y,pw,ph,16,1,0x1effffff);
  Font.BOLD.drawMid(MenuText.t("settings"),x+20,y+24,14,TEXT);
  button(MenuText.t("done"),x+pw-78,y+12,62,24,true,this::close);
  float tx=x+16,size=10.5f,total=0;
  for(String k:TABS)total+=Font.SEMIBOLD.width(MenuText.t(k),size)+22+4;
  if(total>pw-32)size*=(pw-32)/total;
  for(int i=0;i<TABS.length;i++){
   String label=MenuText.t(TABS[i]);float tw=Font.SEMIBOLD.width(label,size)+22;final int index=i;boolean on=tab==i;
   glowRect(TABS[i],tx,y+46,tw,24,8,on,hover(tx,y+46,tw,24));
   Font.SEMIBOLD.drawMidCentered(label,tx+tw/2,y+58,size,on?TEXT:TEXT2);
   click(tx,y+46,tw,24,()->{if(tab!=index){tab=index;tabAnim=0;city=null;Sounds.play("ui_click",1);}});
   tx+=tw+4;
  }
  R2D.rect(x+16,y+78,pw-32,1,0,0x18ffffff);
  tabAnim=Anim.to(tabAnim,1,12);
  float old=R2D.alpha;R2D.alpha=old*tabAnim;
  float cx=x+20,cy=y+92+8*(1-tabAnim),cw=pw-40;
  float end=switch(tab){
   case 0->wallpaper(t,cx,cy,cw);
   case 1->time(t,cx,cy,cw);
   case 2->fonts(t,cx,cy,cw);
   case 3->animations(t,cx,cy,cw);
   case 4->look(t,cx,cy,cw);
   default->language(t,cx,cy,cw);
  };
  R2D.alpha=old;
  float want=end-8*(1-tabAnim)-y+18;height=height<0?want:Anim.to(height,want,14);// the panel hugs the tab
 }
 private static String[] labels(String prefix,String[] modes){String[] l=new String[modes.length];for(int i=0;i<modes.length;i++)l[i]=MenuText.t(prefix+modes[i]);return l;}
 private float wallpaper(ThemeModule t,float x,float y,float w){
  y+=segment(null,labels("wp.",t.wallpaper.modes),t.wallpaper,x,y,w);
  y+=whiteSlider(t.wallpaperBlur,MenuText.t("wp.blur"),x,y,w);
  y+=whiteSlider(t.wallpaperSpeed,MenuText.t("wp.speed"),x,y,w)+4;
  button(MenuText.t("wp.import"),x,y,w,28,true,()->{
   // A pasted path avoids native file dialogs, which are fragile inside a running game.
   String value=client.keyboard.getClipboard().trim();if(value.length()>1&&value.startsWith("\"")&&value.endsWith("\""))value=value.substring(1,value.length()-1);
   try{WallpaperFiles.install(Path.of(value),Montana.dir());t.wallpaper.set(AnimatedWallpaper.CUSTOM_MODE);save();message=MenuText.t("wp.ok");}
   catch(InvalidPathException ex){message=MenuText.t("wp.badpath");}
   catch(Exception ex){message=ex.getMessage()==null?MenuText.t("wp.badpath"):ex.getMessage();}
  });y+=36;
  Font.MEDIUM.drawMid(Font.MEDIUM.trim(message==null?MenuText.t("wp.hint"):message,10,w),x,y+6,10,HINT);y+=22;
  button(MenuText.t("wp.folder"),x,y,w,26,false,()->{try{Files.createDirectories(Montana.dir());net.minecraft.util.Util.getOperatingSystem().open(Montana.dir().toFile());}catch(Exception ex){Montana.LOG.warn("Wallpaper folder",ex);}});
  return y+26;
 }
 private float time(ThemeModule t,float x,float y,float w){
  caption(MenuText.t("time.zone"),x,y+3);
  float bw=150,bx=x+w-bw;
  glowRect("zone",bx,y+1,bw,18,5,false,hover(bx,y,bw,20));
  Font.MEDIUM.drawMidCentered(MenuText.zoneName(t.timeZone.index()),bx+bw/2,y+10,10,TEXT);
  Icons.draw("chevron-left",bx+10,y+10,9,TEXT2);Icons.draw("chevron-right",bx+bw-10,y+10,9,TEXT2);
  click(bx,y,bw/2,20,()->{t.timeZone.cycle(-1);save();});click(bx+bw/2,y,bw/2,20,()->{t.timeZone.cycle(1);save();});
  y+=28;
  y+=toggle(t.clock24,MenuText.t("time.24"),x,y,w)+6;
  caption(MenuText.t("time.city"),x,y);y+=16;
  boolean edit=city!=null;String value=edit?city+((System.currentTimeMillis()/500&1)==0?"_":" "):t.weatherCity.get();
  glowRect("city",x,y,w,28,8,edit,!edit&&hover(x,y,w,28));
  Font.MEDIUM.drawMid(Font.MEDIUM.trimStart(value.isEmpty()?"—":value,11,w-20),x+10,y+14,11,TEXT);
  click(x,y,w,28,()->city=t.weatherCity.get());y+=34;
  Font.MEDIUM.drawMid(Font.MEDIUM.trim(edit?MenuText.t("time.edit"):LockWeather.display(t.weatherCity.get()),10,w),x,y+6,10,HINT);
  return y+14;
 }
 private float fonts(ThemeModule t,float x,float y,float w){
  caption(MenuText.t("font.clock"),x,y);y+=16;
  y+=fontGrid(t.clockFont,MenuText.clock(MenuText.now()),x,y,w)+10;
  caption(MenuText.t("font.hello"),x,y);y+=16;
  return y+fontGrid(t.helloFont,"Hello",x,y,w);
 }
 /** Chips that each preview the sample in their own font; four per row. Returns the height used. */
 private float fontGrid(dev.montana.core.ModeSetting s,String sample,float x,float y,float w){
  int cols=4;float gap=6,cw=(w-gap*(cols-1))/cols,ch=46;String[] modes=s.modes;
  for(int i=0;i<modes.length;i++){final int index=i;float bx=x+(i%cols)*(cw+gap),by=y+(i/cols)*(ch+gap);boolean on=s.index()==i,hv=hover(bx,by,cw,ch);
   glowRect(modes[i]+s.name,bx,by,cw,ch,9,on,hv);
   Font f=MenuText.font(modes[i]);float size=Math.min(20,20*(cw-14)/Math.max(1,f.width(sample,20)));
   f.drawMidCentered(sample,bx+cw/2,by+19,size,on?TEXT:0xffd8d8dc);
   Font.MEDIUM.drawMidCentered(modes[i],bx+cw/2,by+37,8.5f,TEXT2);
   click(bx,by,cw,ch,()->{s.setIndex(index);save();Sounds.play("ui_click",1);});
  }
  int rows=(modes.length+cols-1)/cols;return rows*ch+(rows-1)*gap;
 }
 private float animations(ThemeModule t,float x,float y,float w){
  y+=segment(MenuText.t("anim.level"),labels("anim.",t.animations.modes),t.animations,x,y,w);
  y+=segment(MenuText.t("anim.style"),labels("anim.",t.helloStyle.modes),t.helloStyle,x,y,w);
  y+=toggle(t.hello,MenuText.t("anim.hello"),x,y,w);
  y+=toggle(t.helloSound,MenuText.t("anim.helloSound"),x,y,w);
  y+=toggle(t.menuSnow,MenuText.t("anim.snow"),x,y,w);
  return y+2+whiteSlider(t.speed,MenuText.t("anim.speed"),x,y+2,w)-6;
 }
 private float look(ThemeModule t,float x,float y,float w){
  y+=toggle(t.hoverGlow,MenuText.t("look.hover"),x,y,w);
  y+=whiteSlider(t.glowStrength,MenuText.t("look.glow"),x,y,w);
  y+=toggle(t.clockGlow,MenuText.t("look.clockGlow"),x,y,w)+6;
  caption(MenuText.t("look.island"),x,y);y+=16;
  y+=toggle(t.islandWeather,MenuText.t("look.weather"),x,y,w);
  y+=toggle(t.islandMusic,MenuText.t("look.music"),x,y,w);
  var island=ModuleManager.get(DynamicIsland.class);
  if(island!=null){boolean hv=hover(x,y,w,24);float k=ease(island,1,island.isEnabled()?1:0,16),sx=x+w-34;
   Font.MEDIUM.drawMid(MenuText.t("look.game"),x,y+12,11,hv?TEXT:0xffd8d8dc);
   R2D.rect(sx,y+4,34,18,9,Colors.lerp(0xff2c2c31,0xfff5f5f7,k));R2D.circle(sx+9+16*k,y+13,7,Colors.lerp(0xffbdbdc3,0xff0b0b0d,k));
   click(x,y,w,24,()->{island.toggle();save();Sounds.play(island.isEnabled()?Sounds.TOGGLE_ON:Sounds.TOGGLE_OFF,1);});y+=26;}
  return y;
 }
 private float language(ThemeModule t,float x,float y,float w){
  Font.MEDIUM.drawMid(MenuText.t("lang.note"),x,y+6,10.5f,TEXT2);y+=20;
  int n=MenuText.CODES.length,cols=2;float gap=6,cw=(w-gap)/cols,rh=30;
  for(int i=0;i<n;i++){final int index=i;float bx=x+(i%cols)*(cw+gap),by=y+(i/cols)*(rh+5);
   String code=MenuText.CODES[i];boolean on=t.menuLanguage.is(code),hv=hover(bx,by,cw,rh);
   glowRect(code,bx,by,cw,rh,8,on,hv);
   Flags.draw(code,bx+10,by+rh/2-6.5f,20,13);
   Font.SEMIBOLD.drawMid(MenuText.NAMES[i],bx+38,by+rh/2,11,TEXT);
   Font.MEDIUM.drawMidRight(Font.MEDIUM.trim(MenuText.HELLO[i],10,cw*.4f),bx+cw-10,by+rh/2,10,TEXT2);
   click(bx,by,cw,rh,()->{setLanguage(code);Sounds.play("ui_click",1);});
  }
  y+=((n+cols-1)/cols)*(rh+5)+2;
  button(MenuText.t("lang.replay"),x,y,w,26,false,()->{save();client.setScreen(new MontanaLockScreen(true));});
  return y+26;
 }
 static void setLanguage(String code){var t=ThemeModule.I;if(t==null||t.menuLanguage.is(code))return;t.menuLanguage.set(code);LockWeather.invalidate();save();}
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
 @Override public void close(){if(!closing){closing=true;save();Sounds.play("ui_close",1);}}
}
