package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.util.Util;
/**
 * Aligns the client tick phase with the moment server tick packets arrive, so input is sampled and
 * sent right after fresh world state comes in. Removes up to one tick (50 ms) of phase lag; it cannot
 * change the network ping itself.
 */
public final class TickSync extends Module {
 public static TickSync I;
 private final NumberSetting offset=num("Сдвиг после прихода пакета",0,25,1,2).suffix(" мс");
 private final NumberSetting speed=num("Скорость подстройки",.1,1,.1,.5);
 private static volatile double phX=1,phY;private static volatile long lastArrival;private static volatile int samples;
 public TickSync(){super("Tick Sync","Подстраивает тик клиента под момент прихода пакета сервера: меньше задержка между событием и твоим действием (до 50 мс)",Category.UTILITIES,"activity");I=this;}
 @Override public void onDisable(){samples=0;}
 public static void onPacket(Object pk){
  var m=I;if(m==null||!m.isEnabled())return;
  if(!(pk instanceof EntityS2CPacket||pk instanceof EntityVelocityUpdateS2CPacket||pk instanceof WorldTimeUpdateS2CPacket))return;
  long now=Util.getMeasuringTimeMs();
  if(now-lastArrival>20){double a=2*Math.PI*(now%50)/50.0;phX=phX*.9+Math.cos(a)*.1;phY=phY*.9+Math.sin(a)*.1;samples++;}
  lastArrival=now;
 }
 public static float adjust(long t,float delta,float tickTime){
  var m=I;if(m==null||!m.isEnabled()||samples<10||tickTime<=0)return delta;
  var mc=MinecraftClient.getInstance();if(mc.world==null||mc.isInSingleplayer())return delta;
  if(Util.getMeasuringTimeMs()-lastArrival>1000)return delta;
  double target=((Math.atan2(phY,phX)/(2*Math.PI))*50+50)%50+m.offset.d();
  double next=t+(1-delta)*tickTime;
  double err=(((next-target)%tickTime)+tickTime*1.5)%tickTime-tickTime/2;
  double step=Math.max(-1,Math.min(1,err))*m.speed.d();
  return (float)Math.max(0,Math.min(.999,delta+step/tickTime));
 }
}
