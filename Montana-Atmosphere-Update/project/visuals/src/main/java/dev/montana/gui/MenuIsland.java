package dev.montana.gui;

import dev.montana.core.ModuleManager;
import dev.montana.hud.Island;
import dev.montana.hud.MediaHud;
import dev.montana.modules.ThemeModule;

/** The shared Dynamic Island on the welcome screens: clock and weather satellites, current track, date and weather on hover. */
final class MenuIsland {
 private final Island island=new Island();
 String editing;// city text while editing, or null

 boolean contains(float mx,float my){return island.contains(mx,my);}

 void draw(float sw,float mx,float my){
  var theme=ThemeModule.I;String city=theme==null?"":theme.weatherCity.get();
  boolean weather=theme==null||theme.islandWeather.on();
  var now=MenuText.now();
  island.left=MenuText.clock(now);
  island.right=weather?LockWeather.brief(city):"";island.rightIcon=island.right.isEmpty()?null:LockWeather.icon(city);
  island.glowMul=theme==null?1:theme.glowStrength.f();island.hoverGlow=theme==null||theme.hoverGlow.on();
  var v=island.view;v.progress=-1;
  var media=theme==null||theme.islandMusic.on()?ModuleManager.get(MediaHud.class):null;var track=media==null?null:media.musicInfo();
  if(island.over||editing!=null){
   v.kind=Island.INFO;v.title=MenuText.date(now);
   v.sub=editing!=null?MenuText.t("time.city")+": "+editing+"_":weather?LockWeather.display(city):"Montana";
  }else if(track!=null){
   v.kind=Island.MUSIC;v.title=track.title();v.sub=track.artist();v.progress=track.duration()>0?(float)(track.position()/track.duration()):-1;
  }else{v.kind=Island.IDLE;v.title="Montana";v.sub="";}
  island.draw(sw/2,14,mx,my);
 }
}
