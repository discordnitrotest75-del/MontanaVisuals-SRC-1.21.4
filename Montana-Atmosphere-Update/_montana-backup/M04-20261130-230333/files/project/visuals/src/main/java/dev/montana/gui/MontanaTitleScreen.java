package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.core.ConfigManager;
import dev.montana.render.*;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import org.lwjgl.glfw.GLFW;

/** Unlocked menu: Dynamic Island on top, date and clock, a row of round glass buttons, Language and Settings at the top right. */
public final class MontanaTitleScreen extends TitleScreen {
 private static final String[] LABELS={"single","multi","options","quit"};
 private static final String[] ICONS={"box","users","settings","x"};
 private static final float TOP_BUTTON=34;
 private final float[] hover=new float[LABELS.length];
 private final MenuIsland island=new MenuIsland();
 private final LiquidGlass langButton=new LiquidGlass(),gearButton=new LiquidGlass();
 private int selected=-1,hovered=-1,shownLang=-1,previousLang;private long langChanged;
 private float entrance,rowY,size,gap,rowX,langX,gearX,topY=14,textFade=1;
 @Override protected void init(){}// keep vanilla title widgets out of the custom menu
 private boolean disabled(int i){return i==1&&!client.isMultiplayerEnabled();}
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  R2D.uiScale=1;R2D.begin(ctx);
  try{
   float w=R2D.width(),h=R2D.height(),mx=R2D.mx(mouseX),my=R2D.my(mouseY);
   if(!AnimatedWallpaper.draw(ctx,w,h))R2D.rect(0,0,w,h,0,0xff0e1420);
   entrance=Anim.to(entrance,1,6);float e=Anim.easeOutCubic(entrance);
   R2D.rect(0,0,w,h,0,Colors.withAlphaF(0x05080f,.25f+.20f*e));
   if(ThemeModule.I==null||ThemeModule.I.menuSnow.on())MenuSnow.draw(w,h,1);
   int lang=MenuText.lang();if(shownLang!=lang){if(shownLang>=0){previousLang=shownLang;langChanged=System.nanoTime();textFade=0;}shownLang=lang;}
   textFade=Anim.to(textFade,1,9);
   R2D.alpha=e;
   island.draw(w,mx,my);
   var now=MenuText.now();float top=h*.22f+(1-e)*16;
   R2D.alpha=e*(.35f+.65f*textFade);
   Font.MEDIUM.drawMidCentered(MenuText.date(now),w/2,top,17,0xe6ffffff);
   R2D.alpha=e;
   MenuText.font(ThemeModule.I==null?"Rounded":ThemeModule.I.clockFont.get()).drawMidCentered(MenuText.clock(now),w/2,top+Math.min(58,h*.12f),Math.min(92,h*.19f),0xf5ffffff);
   int count=LABELS.length;
   size=Math.min(54,w/9);gap=Math.min(30,size*.55f);float total=count*size+(count-1)*gap;rowX=(w-total)/2;rowY=Math.max(top+Math.min(116,h*.24f)+40,h*.62f);
   int nowHovered=-1;
   for(int i=0;i<count;i++){
    float x=rowX+i*(size+gap),cx=x+size/2,cy=rowY+size/2;boolean in=(mx-cx)*(mx-cx)+(my-cy)*(my-cy)<=size*size/4,off=disabled(i);
    if(in&&!off)nowHovered=i;hover[i]=Anim.to(hover[i],(in||selected==i)&&!off?1:0,12);
    float grow=hover[i]*size*.05f;
    glass(x-grow/2,rowY-grow/2,size+grow,size+grow,(size+grow)/2);
    if(hover[i]>0.01f)R2D.circle(cx,cy,(size+grow)/2,Colors.withAlphaF(0xffffff,.16f*hover[i]));
    Icons.draw(ICONS[i],cx,cy,size*.36f,off?0x80ffffff:0xffffffff);
    R2D.alpha=e*(.35f+.65f*textFade);
    Font.MEDIUM.drawMidCentered(MenuText.t(LABELS[i]),cx,rowY+size+14,11,off?0x80ffffff:Colors.withAlphaF(0xffffff,.78f+.22f*hover[i]));
    R2D.alpha=e;
   }
   if(nowHovered!=hovered){if(nowHovered>=0)dev.montana.util.Sounds.play("ui_hover",1f);hovered=nowHovered;}
   gearX=w-14-TOP_BUTTON;langX=gearX-8-TOP_BUTTON;
   boolean overLang=langButton.draw(langX,topY,TOP_BUTTON,TOP_BUTTON,TOP_BUTTON/2,mx,my,false);
   languageLabel(langX+TOP_BUTTON/2,topY+TOP_BUTTON/2,overLang);
   boolean overGear=gearButton.draw(gearX,topY,TOP_BUTTON,TOP_BUTTON,TOP_BUTTON/2,mx,my,false);
   Icons.draw("settings",gearX+TOP_BUTTON/2,topY+TOP_BUTTON/2,14,overGear?0xffffffff:0xd9ffffff);
   boolean socialHover=inside(mx,my,12,h-28,188,24);Icons.draw("navigation",23,h-16,12,socialHover?0xffffffff:0xaaffffff);
   Font.MEDIUM.drawMid("t.me/montanavisuals",35,h-16,10,socialHover?0xffffffff:0xaaffffff);
   Font.MEDIUM.drawMidRight("Montana "+Montana.VERSION,w-14,h-12,9,0x80ffffff);
   R2D.alpha=1;
  }finally{R2D.end();}
 }
 /** Language code with a short roll animation when it changes. */
 private void languageLabel(float cx,float cy,boolean over){
  float k=Anim.bezier(.22f,1f,.36f,1f,(System.nanoTime()-langChanged)/240_000_000f),old=R2D.alpha;int color=over?0xffffffff:0xd9ffffff;
  R2D.pushScissor(cx-TOP_BUTTON/2,cy-TOP_BUTTON/2,TOP_BUTTON,TOP_BUTTON);
  if(k<1){R2D.alpha=old*(1-k);Font.SEMIBOLD.drawMidCentered(MenuText.CODES[previousLang],cx,cy-10*k,11,color);}
  R2D.alpha=old*k;Font.SEMIBOLD.drawMidCentered(MenuText.code(),cx,cy+10*(1-k),11,color);
  R2D.popScissor();R2D.alpha=old;
 }
 private static void glass(float x,float y,float w,float h,float r){
  if(ThemeModule.I!=null&&ThemeModule.I.needsHudBlur()){Blur.capture();R2D.glass(x,y,w,h,r,0x40ffffff,4,.30f);}
  else R2D.rect(x,y,w,h,r,0x33ffffff);
  R2D.outline(x,y,w,h,r,1,0x2effffff);
 }
 private static boolean inside(float mx,float my,float x,float y,float w,float h){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
 private int buttonAt(float mx,float my){for(int i=0;i<LABELS.length;i++){float cx=rowX+i*(size+gap)+size/2,cy=rowY+size/2;if((mx-cx)*(mx-cx)+(my-cy)*(my-cy)<=size*size/4)return i;}return -1;}
 @Override public boolean mouseClicked(double x,double y,int button){
  if(button!=0)return false;float px=R2D.mx(x),py=R2D.my(y);
  if(island.editing!=null&&!island.contains(px,py))island.editing=null;
  if(inside(px,py,12,R2D.height()-28,188,24)){dev.montana.util.SocialLinks.openTelegram();return true;}
  if(inside(px,py,langX,topY,TOP_BUTTON,TOP_BUTTON)){langButton.pressed();MenuSettingsScreen.setLanguage((MenuText.lang()+1)%MenuText.CODES.length);dev.montana.util.Sounds.play("ui_click",1f);return true;}
  if(inside(px,py,gearX,topY,TOP_BUTTON,TOP_BUTTON)){gearButton.pressed();dev.montana.util.Sounds.play("ui_open",1f);client.setScreen(new MenuSettingsScreen(this));return true;}
  if(island.contains(px,py)){island.editing=ThemeModule.I==null?"":ThemeModule.I.weatherCity.get();return true;}
  int i=buttonAt(px,py);if(i>=0){selected=i;activate(i);return true;}
  return false;
 }
 @Override public boolean charTyped(char c,int mods){if(island.editing!=null){if(!Character.isISOControl(c)&&island.editing.length()<80)island.editing+=c;return true;}return false;}
 @Override public boolean keyPressed(int key,int scan,int modifiers){
  if(island.editing!=null){
   String text=island.editing;
   if(key==GLFW.GLFW_KEY_BACKSPACE&&!text.isEmpty())island.editing=text.substring(0,text.length()-1);
   else if(key==GLFW.GLFW_KEY_ESCAPE)island.editing=null;
   else if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){if(ThemeModule.I!=null){ThemeModule.I.weatherCity.set(text.trim());ConfigManager.saveState();}LockWeather.invalidate();island.editing=null;}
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
