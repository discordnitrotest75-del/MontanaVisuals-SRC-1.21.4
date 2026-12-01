package dev.montana.gui;

import dev.montana.core.ModuleManager;
import dev.montana.hud.MediaHud;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;

/**
 * Dynamic-Island capsule at the top centre: time, weather and a small status (current track). Its size follows a damped
 * spring, so window resizes and the hover expansion (date + full weather line) morph instead of jumping.
 */
final class MenuIsland {
 private static final float K=240,DAMP=2*(float)Math.sqrt(K)*.78f,TOP=14,ROW=34;
 private float w=-1,h,vw,vh,expand,content=1;private String shown="";
 float x,y=TOP;private boolean over;
 String editing;// city text while editing, or null

 boolean contains(float mx,float my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}

 void draw(float sw,float mx,float my){
  var theme=ThemeModule.I;String city=theme==null?"":theme.weatherCity.get();
  var now=MenuText.now();String clock=MenuText.clock(now),temp=LockWeather.brief(city),status=status();
  String line=editing!=null?MenuText.t("time.city")+": "+editing+"_":LockWeather.display(city);
  float small=Math.min(sw-40,Font.SEMIBOLD.width(clock,13)+(temp.isEmpty()?0:Font.MEDIUM.width(temp,12)+30)+(status.isEmpty()?0:Math.min(170,Font.MEDIUM.width(status,11))+30)+40);
  float big=Math.min(sw-40,Math.max(small,Math.max(Font.MEDIUM.width(MenuText.date(now),12),Font.MEDIUM.width(line,11))+48));
  expand=Anim.to(expand,over||editing!=null?1:0,10);
  float tw=Anim.lerp(small,big,expand),th=ROW+expand*36;
  if(w<0){w=tw;h=th;}
  float dt=Math.min(Anim.dt(),1/30f);
  for(int i=0;i<2;i++){float d=dt/2;vw+=(K*(tw-w)-DAMP*vw)*d;w+=vw*d;vh+=(K*(th-h)-DAMP*vh)*d;h+=vh*d;}
  String key=clock+temp+status;if(!key.equals(shown)){content=0;shown=key;}
  content=Anim.to(content,1,12);
  x=(sw-w)/2;float r=Math.min(h/2,ROW/2+2);
  R2D.shadow(x,y+3,w,h,r,14,0x50000000);
  LiquidGlass.panel(x,y,w,h,r,.35f*expand);
  R2D.rect(x,y,w,h,r,Colors.withAlphaF(0x050608,.38f));
  over=contains(mx,my);
  float old=R2D.alpha,cy=y+ROW/2;
  R2D.pushScissor(x,y,w,h);
  R2D.alpha=old*(.4f+.6f*content);
  float cx=x+w/2-small/2+20;
  Font.SEMIBOLD.drawMid(clock,cx,cy,13,0xffffffff);cx+=Font.SEMIBOLD.width(clock,13)+16;
  if(!temp.isEmpty()){Icons.draw(LockWeather.icon(city),cx+6,cy,11,0xe6ffffff);Font.MEDIUM.drawMid(temp,cx+16,cy,12,0xe6ffffff);cx+=Font.MEDIUM.width(temp,12)+30;}
  if(!status.isEmpty()){Icons.draw("music",cx+6,cy,10,0xccffffff);Font.MEDIUM.drawMid(Font.MEDIUM.trim(status,11,170),cx+16,cy,11,0xb3ffffff);}
  if(expand>.02f){
   R2D.alpha=old*expand*expand;
   Font.MEDIUM.drawMidCentered(MenuText.date(now),x+w/2,y+ROW+6,12,0xe6ffffff);
   Font.MEDIUM.drawMidCentered(Font.MEDIUM.trim(line,11,w-32),x+w/2,y+ROW+24,11,0xa8ffffff);
  }
  R2D.popScissor();R2D.alpha=old;
 }
 private static String status(){var media=ModuleManager.get(MediaHud.class);var track=media==null?null:media.musicInfo();return track==null?"":track.title();}
}
