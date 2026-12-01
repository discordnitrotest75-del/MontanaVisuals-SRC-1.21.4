package dev.montana.hud;

import dev.montana.core.*;
import dev.montana.render.*;
import dev.montana.util.Tps;
import net.minecraft.client.MinecraftClient;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Compact, movable Montana status pill; settings control individual status fields. */
public final class DynamicIsland extends HudModule {
 public static DynamicIsland I;
 final ModeSetting style=mode("Стиль","Компактный","Компактный","Полный");
 final BoolSetting username=bool("Имя игрока",true),fps=bool("FPS",true),ping=bool("Пинг",true),tps=bool("TPS",false),clock=bool("Время",false),music=bool("Музыка",true),notifications=bool("Уведомления",true);
 final BoolSetting customPanel, spectrum, progress, time;
 final ModeSetting brand;
 final ColorSetting panelColor, borderColor, titleColor, detailColor, musicColor;
 final NumberSetting corner, musicSpeed;
 public DynamicIsland(){super("Dynamic Island","Компактная панель Montana и уведомления", "activity",.40f,.025f);I=this;w=210;h=30;
  group("Оформление");brand=mode("Надпись Montana","Обычная","Обычная","Пульсация","Печать","Скрыть");customPanel=bool("Свой фон островка",false);panelColor=color("Цвет фона",ColorSetting.Mode.CUSTOM,0xdf111e31);borderColor=color("Цвет рамки",ColorSetting.Mode.CUSTOM,0x8090c9ee);corner=num("Скругление",0,29,1,15);panelColor.visibleIf(customPanel::on);borderColor.visibleIf(customPanel::on);
  group("Музыка");titleColor=color("Цвет названия",ColorSetting.Mode.CUSTOM,0xffeff8ff);detailColor=color("Цвет исполнителя и времени",ColorSetting.Mode.CUSTOM,0xffa9c3da);musicColor=color("Цвет музыки",ColorSetting.Mode.CUSTOM,0xff8fcfff);spectrum=bool("Анимация полосок",true);progress=bool("Полоса прогресса",true);time=bool("Время трека",true);musicSpeed=num("Скорость полосок",0.2,3,0.1,1);musicSpeed.visibleIf(spectrum::on);
 }
 private void panel(float height){float r=Math.min(corner.f(),height/2);if(!customPanel.on()){HudStyle.panel(0,0,w,height,r);return;}R2D.shadow(0,2,w,height,r,6,0x46000000);R2D.rect(0,0,w,height,r,panelColor.get());R2D.outline(0,0,w,height,r,1,borderColor.get());}
 public boolean showsNotifications(){return isEnabled()&&notifications.on()&&!showingMusic();}
 public boolean showingMusic(){var media=ModuleManager.get(MediaHud.class);return isEnabled()&&music.on()&&media!=null&&media.isEnabled()&&media.isMusicPlaying();}
 protected void draw(){
  var mc=MinecraftClient.getInstance();if(mc.player==null)return;
  String note=notifications.on()?Notifications.currentText():null;
  var media=ModuleManager.get(MediaHud.class);
  var track=music.on()&&media!=null&&media.isEnabled()?media.musicInfo():null;
  if(track!=null){
   String title=track.title();String artist=track.artist();String timing=fmt(track.position())+" / "+(track.duration()>0?fmt(track.duration()):"--:--");
   float textWidth=Math.max(Font.SEMIBOLD.width(title,12),Font.MEDIUM.width(artist,10));
   w=Anim.to(w,Math.max(240,Math.min(350,textWidth+100)),12);h=58;
   panel(h);
   float t=(System.nanoTime()%10_000_000_000L)/1_000_000_000f;
   if(spectrum.on())for(int i=0;i<4;i++){float bar=4+(float)(Math.sin(t*musicSpeed.f()*(4.1+i*.45)+i*1.7)*.5+.5)*13;R2D.rect(12+i*4,26-bar/2,2.5f,bar,1.2f,musicColor.get(i*.12f));}
   Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(title,12,Math.max(0,w-102)),34,18,12,titleColor.get());
   float reserve=time.on()?Font.MEDIUM.width(timing,9.5f)+16:10;
   Font.MEDIUM.drawMid(Font.MEDIUM.trim(artist,10,Math.max(0,w-34-reserve)),34,33,10,detailColor.get());
   if(time.on())Font.MEDIUM.drawMidRight(timing,w-10,33,9.5f,detailColor.get());
   if(progress.on()){float barW=Math.max(0,w-44);R2D.rect(34,47,barW,2.2f,1,0x405c536c);
   if(track.duration()>0)R2D.rect(34,47,barW*(float)Math.max(0,Math.min(1,track.position()/track.duration())),2.2f,1,musicColor.get());}
   return;
  }
  List<String> fields=new ArrayList<>();
  if(note!=null)fields.add(note);
  else {
   if(!brand.is("Скрыть")){
    String label=style.is("Полный")?"MONTANA VISUALS":"MONTANA";
    if(brand.is("Печать")){int count=(int)((System.currentTimeMillis()%5000L)/180);label=label.substring(0,Math.min(label.length(),count));}
    fields.add(label);
   }
   if(username.on())fields.add(Font.MEDIUM.trim(dev.montana.modules.StreamerMode.hideName()?"Игрок":mc.player.getName().getString(),11,105));
   if(ping.on()){var handler=mc.getNetworkHandler();var entry=handler==null?null:handler.getPlayerListEntry(mc.player.getUuid());if(entry!=null)fields.add(entry.getLatency()+" ms");}
   if(fps.on())fields.add(dev.montana.modules.HighFps.fpsLabel(mc.getCurrentFps()));
   if(tps.on())fields.add(String.format(Locale.ROOT,"%.1f TPS",Tps.value()));
   if(clock.on())fields.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
  }
  float wanted=38;for(String field:fields)wanted+=Font.SEMIBOLD.width(field,11.5f)+12;
  w=Anim.to(w,Math.max(100,wanted),11);h=Anim.to(h,30,12);
  panel(h);PixelLogo.draw(11,9,12,Colors.accent());
  float x=31;for(int i=0;i<fields.size();i++){
   String text=Font.SEMIBOLD.trim(fields.get(i),11.5f,Math.max(0,w-x-9));if(text.isEmpty())continue;int color=i==0?0xffeef3fb:0xffb8c3d2;
   if(i==0&&note==null&&!brand.is("Скрыть")&&brand.is("Пульсация")){int a=(int)(170+85*(.5+.5*Math.sin(System.nanoTime()/600_000_000d)));color=(a<<24)|0x00eef3fb;}
   Font.SEMIBOLD.drawMid(text,x,15,11.5f,color);x+=Font.SEMIBOLD.width(text,11.5f)+12;
  }

 }
 private static String fmt(double seconds){long n=(long)Math.max(0,seconds);return String.format(Locale.ROOT,"%d:%02d",n/60,n%60);}
}
