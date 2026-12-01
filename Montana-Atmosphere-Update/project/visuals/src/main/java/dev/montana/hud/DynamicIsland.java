package dev.montana.hud;

import dev.montana.core.*;
import dev.montana.gui.MenuText;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import dev.montana.util.Tps;
import net.minecraft.client.MinecraftClient;
import java.util.Locale;

/**
 * In-game Dynamic Island, the same component as in the menu: nickname in the capsule, clock on the left, FPS / ping on the
 * right; module toggles, notifications and music morph it. Always centred horizontally; with the chat open it expands on hover.
 */
public final class DynamicIsland extends HudModule {
 public static DynamicIsland I;
 final BoolSetting username=bool("Имя игрока",true),fps=bool("FPS",true),ping=bool("Пинг",true),tps=bool("TPS",false),clock=bool("Время",true),music=bool("Музыка",true),notifications=bool("Уведомления",true),binds=bool("Бинды и переключения",true);
 private final Island island=new Island();
 private String toggleName;private boolean toggleOn;private long toggleAt;
 public DynamicIsland(){super("Dynamic Island","Островок Montana: время, FPS, пинг, музыка, бинды и уведомления","activity",.40f,.012f);I=this;w=210;h=30;setEnabledSilent(true);}

 /** Called when a module is switched; true when the island shows it, so no separate toast is needed. */
 public static boolean toggled(dev.montana.core.Module m){
  var d=I;if(d==null||!d.isEnabled()||!d.binds.on()||m==d)return false;
  d.toggleName=m.name;d.toggleOn=m.isEnabled();d.toggleAt=System.currentTimeMillis();return true;
 }
 public boolean showsNotifications(){return isEnabled()&&notifications.on()&&!showingMusic();}
 public boolean showingMusic(){var media=ModuleManager.get(MediaHud.class);return isEnabled()&&music.on()&&media!=null&&media.isEnabled()&&media.isMusicPlaying();}

 protected void draw(){
  var mc=MinecraftClient.getInstance();if(mc.player==null)return;
  var theme=ThemeModule.I;
  island.glowMul=theme==null?1:theme.glowStrength.f();island.hoverGlow=theme==null||theme.hoverGlow.on();
  island.left=clock.on()?MenuText.clock(MenuText.now()):"";
  StringBuilder right=new StringBuilder();
  if(fps.on())right.append(mc.getCurrentFps()).append(" fps");
  var handler=mc.getNetworkHandler();var entry=handler==null?null:handler.getPlayerListEntry(mc.player.getUuid());
  if(ping.on()&&entry!=null&&!mc.isInSingleplayer()){if(!right.isEmpty())right.append("  ");right.append(entry.getLatency()).append(" ms");}
  if(tps.on()){if(!right.isEmpty())right.append("  ");right.append(String.format(Locale.ROOT,"%.1f tps",Tps.value()));}
  island.right=right.toString();island.rightIcon=null;
  var v=island.view;v.progress=-1;
  long now=System.currentTimeMillis();
  String note=notifications.on()?Notifications.currentText():null;
  var media=ModuleManager.get(MediaHud.class);var track=music.on()&&media!=null&&media.isEnabled()?media.musicInfo():null;
  float sw=R2D.width(),mx=(R2D.mouseX()-fx*sw)/scale,my=(R2D.mouseY()-fy*R2D.height())/scale;
  boolean chat=mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen;
  if(toggleName!=null&&now-toggleAt<1800){v.kind=Island.TOGGLE;v.title=toggleName;v.on=toggleOn;v.sub=MenuText.t(toggleOn?"on":"off");}
  else if(note!=null){v.kind=Island.NOTE;v.title=note;v.sub="";}
  else if(chat&&island.over){
   v.kind=Island.INFO;var server=mc.getCurrentServerEntry();v.title=server!=null?server.address:MenuText.t("single");
   var p=mc.player.getBlockPos();v.sub=p.getX()+"  "+p.getY()+"  "+p.getZ();
  }else if(track!=null){v.kind=Island.MUSIC;v.title=track.title();v.sub=track.artist();v.progress=track.duration()>0?(float)(track.position()/track.duration()):-1;}
  else{v.kind=Island.IDLE;v.title="Montana";v.sub=username.on()?Font.MEDIUM.trim(dev.montana.modules.StreamerMode.hideName()?"Игрок":mc.player.getName().getString(),11.5f,105):"";}
  if(!chat)mx=my=-1e4f;
  w=Math.max(100,island.frameWidth());h=Math.max(30,island.h);
  island.draw(w/2,0,mx,my);
  fx=Math.max(0,(sw-w*scale)/2/sw);// keep it centred as the island morphs
 }
}
