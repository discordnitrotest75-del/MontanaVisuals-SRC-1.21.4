package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.core.ConfigManager;
import dev.montana.core.ModuleManager;
import dev.montana.hud.MediaHud;
import dev.montana.render.*;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import org.lwjgl.glfw.GLFW;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Unlocked menu: date, clock, weather, media pill and a row of round glass buttons over the winter wallpaper. */
public final class MontanaTitleScreen extends TitleScreen {
 private static final Locale RU=Locale.forLanguageTag("ru");
 private static final DateTimeFormatter DATE_FORMAT=DateTimeFormatter.ofPattern("EEEE, d MMMM",RU),CLOCK_FORMAT=DateTimeFormatter.ofPattern("HH:mm");
 private static final String[] LABELS={"Одиночная","Сетевая","Настройки","Выход"};
 private static final String[] ICONS={"box","users","settings","x"};
 private final float[] hover=new float[LABELS.length];
 private int selected=-1,hovered=-1;private float entrance,weatherY,rowY,size,gap,rowX,wallX,wallY;private boolean playedOpen,editingCity;private String cityInput="";
 @Override protected void init(){if(!playedOpen){playedOpen=true;}}
 private boolean disabled(int i){return i==1&&!client.isMultiplayerEnabled();}
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  R2D.uiScale=1;R2D.begin(ctx);
  try{
   float w=R2D.width(),h=R2D.height(),mx=R2D.mx(mouseX),my=R2D.my(mouseY);
   if(!AnimatedWallpaper.draw(ctx,w,h))R2D.rect(0,0,w,h,0,0xff0e1420);
   entrance=Anim.to(entrance,1,6);float e=Anim.easeOutCubic(entrance);
   R2D.rect(0,0,w,h,0,Colors.withAlphaF(0x05080f,.25f+.20f*e));
   if(dev.montana.modules.ThemeModule.I==null||dev.montana.modules.ThemeModule.I.menuSnow.on())MenuSnow.draw(w,h,1);
   R2D.alpha=e;
   // Media pill (only when something is playing).
   var media=ModuleManager.get(MediaHud.class);var track=media==null?null:media.musicInfo();
   if(track!=null){float pw=Math.min(280,w-40),px=(w-pw)/2,py=18;glass(px,py,pw,40,20);Icons.draw("music",px+22,py+20,14,0xffffffff);
    Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(track.title(),12,pw-56),px+40,py+14,12,0xffffffff);Font.MEDIUM.drawMid(Font.MEDIUM.trim(track.artist(),10,pw-56),px+40,py+28,10,0xb3ffffff);}
   var now=LocalDateTime.now();String date=now.format(DATE_FORMAT);date=date.substring(0,1).toUpperCase(RU)+date.substring(1);
   float top=h*.20f+(1-e)*16;
   Font.MEDIUM.drawMidCentered(date,w/2,top,17,0xe6ffffff);
   Font.ROUNDED.drawMidCentered(now.format(CLOCK_FORMAT),w/2,top+Math.min(58,h*.12f),Math.min(92,h*.19f),0xf5ffffff);
   weatherY=top+Math.min(58,h*.12f)+Math.min(58,h*.12f);
   String city=ThemeModule.I==null?"":ThemeModule.I.weatherCity.get();
   String weather=editingCity?"Город: "+cityInput+"_   Enter — сохранить":LockWeather.display(city);
   float ww=Math.min(320,Font.MEDIUM.width(weather,12)+34);glass(w/2-ww/2,weatherY-13,ww,26,13);
   Icons.draw("cloud",w/2-ww/2+15,weatherY,11,0xffffffff);Font.MEDIUM.drawMidCentered(Font.MEDIUM.trim(weather,12,ww-40),w/2+6,weatherY,12,0xf0ffffff);
   // Round buttons.
   int count=LABELS.length;
   size=Math.min(54,w/9);gap=Math.min(30,size*.55f);float total=count*size+(count-1)*gap;rowX=(w-total)/2;rowY=Math.max(weatherY+48,h*.66f);
   int nowHovered=-1,slot=0;
   for(int i=0;i<LABELS.length;i++){
    float x=rowX+slot++*(size+gap),cx=x+size/2,cy=rowY+size/2;boolean in=(mx-cx)*(mx-cx)+(my-cy)*(my-cy)<=size*size/4,off=disabled(i);
    if(in&&!off)nowHovered=i;hover[i]=Anim.to(hover[i],(in||selected==i)&&!off?1:0,12);
    float grow=hover[i]*3;
    glass(x-grow/2,rowY-grow/2,size+grow,size+grow,(size+grow)/2);
    if(hover[i]>0.01f)R2D.circle(cx,cy,(size+grow)/2,Colors.withAlphaF(0xffffff,.16f*hover[i]));
    Icons.draw(ICONS[i],cx,cy,size*.36f,off?0x80ffffff:0xffffffff);
    Font.MEDIUM.drawMidCentered(LABELS[i],cx,rowY+size+14,11,off?0x80ffffff:Colors.withAlphaF(0xffffff,.78f+.22f*hover[i]));
   }
   if(nowHovered!=hovered){if(nowHovered>=0)dev.montana.util.Sounds.play("ui_hover",1f);hovered=nowHovered;}
   // Custom wallpaper shortcut (top-right) and version.
   wallX=w-44;wallY=14;glass(wallX,wallY,30,30,15);Icons.draw("image",wallX+15,wallY+15,12,inside(mx,my,wallX,wallY,30,30)?0xffffffff:0xbfffffff);
   boolean socialHover=inside(mx,my,12,h-28,188,24);Icons.draw("navigation",23,h-16,12,socialHover?0xffffffff:0xaaffffff);
   Font.MEDIUM.drawMid("t.me/montanavisuals",35,h-16,10,socialHover?0xffffffff:0xaaffffff);
   Font.MEDIUM.drawMidRight("Montana "+Montana.VERSION,w-14,h-12,9,0x80ffffff);
   R2D.alpha=1;
  }finally{R2D.end();}
 }
 private static void glass(float x,float y,float w,float h,float r){
  if(ThemeModule.I!=null&&ThemeModule.I.needsHudBlur()){Blur.capture();R2D.glass(x,y,w,h,r,0x40ffffff,4,.30f);}
  else R2D.rect(x,y,w,h,r,0x33ffffff);
  R2D.outline(x,y,w,h,r,1,0x2effffff);
 }
 private static boolean inside(float mx,float my,float x,float y,float w,float h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 private int buttonAt(float mx,float my){int slot=0;for(int i=0;i<LABELS.length;i++){float cx=rowX+slot++*(size+gap)+size/2,cy=rowY+size/2;if((mx-cx)*(mx-cx)+(my-cy)*(my-cy)<=size*size/4)return i;}return -1;}
 @Override public boolean mouseClicked(double x,double y,int button){
  if(button!=0)return false;float px=R2D.mx(x),py=R2D.my(y);
  if(inside(px,py,12,R2D.height()-28,188,24)){dev.montana.util.SocialLinks.openTelegram();return true;}
  if(inside(px,py,wallX,wallY,30,30)){
   client.setScreen(new WallpaperScreen(this));return true;
  }
  if(Math.abs(py-weatherY)<14&&Math.abs(px-R2D.width()/2)<160){editingCity=true;cityInput=ThemeModule.I==null?"":ThemeModule.I.weatherCity.get();return true;}
  int i=buttonAt(px,py);if(i>=0){selected=i;activate(i);return true;}
  return false;
 }
 @Override public boolean charTyped(char c,int mods){if(editingCity){if(!Character.isISOControl(c)&&cityInput.length()<80)cityInput+=c;return true;}return false;}
 @Override public boolean keyPressed(int key,int scan,int modifiers){
  if(editingCity){
   if(key==GLFW.GLFW_KEY_BACKSPACE&&!cityInput.isEmpty())cityInput=cityInput.substring(0,cityInput.length()-1);
   else if(key==GLFW.GLFW_KEY_ESCAPE)editingCity=false;
   else if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){if(ThemeModule.I!=null){ThemeModule.I.weatherCity.set(cityInput.trim());ConfigManager.saveState();}LockWeather.invalidate();editingCity=false;}
   return true;
  }
  if(key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_TAB){step(1);return true;}
  if(key==GLFW.GLFW_KEY_LEFT){step(-1);return true;}
  if((key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER)&&selected>=0){activate(selected);return true;}
  return super.keyPressed(key,scan,modifiers);
 }
 private void step(int dir){int n=LABELS.length;int s=selected<0?(dir>0?-1:0):selected;for(int k=0;k<n;k++){s=(s+dir+n)%n;if(!disabled(s))break;}selected=s;dev.montana.util.Sounds.play("ui_hover",1f);}
 private void activate(int i){
  if(disabled(i))return;
  dev.montana.util.Sounds.play("ui_click",1f);
  switch(i){
   case 0 -> client.setScreen(new SelectWorldScreen(this));
   case 1 -> client.setScreen(client.options.skipMultiplayerWarning?new MultiplayerScreen(this):new MultiplayerWarningScreen(this));
   case 2 -> client.setScreen(new OptionsScreen(this,client.options));
   case 3 -> client.scheduleStop();
  }
 }
}
