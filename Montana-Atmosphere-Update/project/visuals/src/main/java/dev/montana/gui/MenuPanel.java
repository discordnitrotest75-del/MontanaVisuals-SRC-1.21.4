package dev.montana.gui;

import dev.montana.core.BoolSetting;
import dev.montana.core.ConfigManager;
import dev.montana.core.ModeSetting;
import dev.montana.core.NumberSetting;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import dev.montana.util.Sounds;
import net.minecraft.client.gui.screen.Screen;
import java.util.IdentityHashMap;
import java.util.Map;

/** Controls of the black settings panel: white chips with a soft glow on hover, iOS-style switches, white sliders, segments. */
abstract class MenuPanel extends MiniScreen {
 static final int TEXT=0xfff5f5f7,TEXT2=0xff9a9aa2,HINT=0xffb9b9c0;
 private final Map<Object,float[]> anim=new IdentityHashMap<>();
 MenuPanel(Screen parent){super("Montana",parent);}

 /** Per-control animation value easing toward target (hover glow, switch knobs). */
 float ease(Object key,int slot,float target,float speed){float[] a=anim.computeIfAbsent(key,k->new float[]{target,target});return a[slot]=Anim.to(a[slot],target,speed);}

 /** Flat chip: soft white glow when hovered (per Theme glow settings), light fill when selected. */
 void glowRect(Object key,float x,float y,float w,float h,float r,boolean on,boolean hover){
  var t=ThemeModule.I;float g=ease(key,0,hover&&(t==null||t.hoverGlow.on())?1:0,14)*(t==null?1:t.glowStrength.f());
  if(g>.01f)R2D.shadow(x,y,w,h,r,12,Colors.withAlphaF(0xffffff,Math.min(.5f,.17f*g)));
  R2D.rect(x,y,w,h,r,on?0x33ffffff:hover?0x1cffffff:0x0affffff);
  R2D.outline(x,y,w,h,r,1,on||hover?0x40ffffff:0x14ffffff);
 }
 @Override protected void button(String label,float x,float y,float w,float h,boolean primary,Runnable r){
  boolean hv=hover(x,y,w,h);glowRect(label,x,y,w,h,8,primary,hv);
  Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(label,10.5f,w-12),x+w/2,y+h/2,10.5f,hv||primary?TEXT:0xffd4d4d8);click(x,y,w,h,()->{Sounds.play("ui_click",1);r.run();});
 }
 static void caption(String text,float x,float y){Font.MEDIUM.drawMid(text.toUpperCase(MenuText.locale()),x,y+6,9.5f,TEXT2);}
 /** Segmented control bound to a mode setting; labels are the visible names of its modes. Returns the height used. */
 float segment(String title,String[] labels,ModeSetting s,float x,float y,float w){
  float top=y;
  if(title!=null){caption(title,x,y);y+=16;}
  R2D.rect(x,y,w,28,9,0xff101012);
  float cw=w/labels.length;
  for(int i=0;i<labels.length;i++){final int index=i;float bx=x+i*cw;boolean on=s.index()==i,hv=hover(bx,y,cw,28);
   if(on||hv)glowRect(labels[i]+s.name,bx+2,y+2,cw-4,24,7,on,hv);
   Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(labels[i],10,cw-8),bx+cw/2,y+14,10,on?TEXT:TEXT2);
   click(bx,y,cw,28,()->{s.setIndex(index);save();Sounds.play("ui_click",1);});
  }
  return y+36-top;
 }
 /** Label on the left, animated switch on the right. Returns the height used. */
 float toggle(BoolSetting s,String label,float x,float y,float w){
  boolean hv=hover(x,y,w,24);
  Font.MEDIUM.drawMid(label,x,y+12,11,hv?TEXT:0xffd8d8dc);
  float k=ease(s,1,s.on()?1:0,16),sx=x+w-34,sy=y+4;
  float g=ease(s,0,hv?1:0,14);if(g>.01f&&(ThemeModule.I==null||ThemeModule.I.hoverGlow.on()))R2D.shadow(sx,sy,34,18,9,10,Colors.withAlphaF(0xffffff,.16f*g));
  R2D.rect(sx,sy,34,18,9,Colors.lerp(0xff2c2c31,0xfff5f5f7,k));
  R2D.circle(sx+9+16*k,sy+9,7,Colors.lerp(0xffbdbdc3,0xff0b0b0d,k));
  click(x,y,w,24,()->{s.set(!s.on());save();Sounds.play(s.on()?Sounds.TOGGLE_ON:Sounds.TOGGLE_OFF,1);});
  return 28;
 }
 /** White slider with the value on the right. Returns the height used. */
 float whiteSlider(NumberSetting s,String label,float x,float y,float w){
  caption(label,x,y);Font.MEDIUM.drawMidRight(s.display(),x+w,y+6,9.5f,TEXT2);
  float ty=y+18,v=(float)s.norm();
  if(Float.isNaN(s.drawValue))s.drawValue=v;s.drawValue=Anim.to(s.drawValue,v,20);
  boolean hv=hover(x-4,ty-7,w+8,16);
  R2D.rect(x,ty,w,3,1.5f,0xff2a2a2f);
  R2D.rect(x,ty,w*s.drawValue,3,1.5f,0xfff5f5f7);
  float kx=x+w*s.drawValue;if(hv)R2D.glowCircle(kx,ty+1.5f,6,8,0x40ffffff);
  R2D.circle(kx,ty+1.5f,hv?6:5,0xffffffff);
  drag(x-4,ty-7,w+8,16,p->{s.set(s.min+(s.max-s.min)*Math.max(0,Math.min(1,(p[0]-x)/w)));});
  return 32;
 }
 static void save(){ConfigManager.saveState();}
}
