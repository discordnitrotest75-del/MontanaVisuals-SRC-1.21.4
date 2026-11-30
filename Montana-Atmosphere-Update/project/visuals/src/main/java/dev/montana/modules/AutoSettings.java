package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
/** One-click settings for this PC and a temporary PvP boost when FPS drops in a fight. */
public final class AutoSettings extends Module {
 public static AutoSettings I;
 private final ButtonSetting pick=button("Подобрать идеальные настройки под ПК",this::pick);
 private final BoolSetting pvp=bool("Тихо снижать графику при просадках в PvP",true);
 private final NumberSetting minFps=num("Порог FPS",30,144,5,60);
 private final BoolSetting noRender=bool("Усиливать No Render в бою",true);
 private final Map<SimpleOption<?>,Object> saved=new LinkedHashMap<>();
 private long lastCombat;private int lowTicks;private boolean boosted;
 public AutoSettings(){super("Auto Settings","Подбор графики под ПК и авто-буст FPS в PvP",Category.UTILITIES,"gauge");I=this;minFps.visibleIf(pvp::on);noRender.visibleIf(pvp::on);}
 public static boolean boostActive(){return I!=null&&I.isEnabled()&&I.boosted&&I.noRender.on();}
 @Override public void onAttack(net.minecraft.entity.Entity target){lastCombat=System.currentTimeMillis();}
 @Override public void onTick(){
  var mc=MinecraftClient.getInstance();var p=mc.player;long now=System.currentTimeMillis();
  if(p==null||!pvp.on()){restore();return;}
  if(p.hurtTime>0)lastCombat=now;
  boolean combat=now-lastCombat<6000;
  lowTicks=combat&&mc.getCurrentFps()<minFps.i()?lowTicks+1:0;
  if(!boosted&&lowTicks>20){
   var o=mc.options;boosted=true;
   set(o.getParticles(),ParticlesMode.MINIMAL);set(o.getEntityShadows(),false);set(o.getCloudRenderMode(),CloudRenderMode.OFF);set(o.getEntityDistanceScaling(),.5);
  }
  if(boosted&&now-lastCombat>8000)restore();
 }
 @Override public void onDisable(){restore();}
 private <T> void set(SimpleOption<T> o,T v){if(!saved.containsKey(o))saved.put(o,o.getValue());o.setValue(v);}
 @SuppressWarnings("unchecked") private void restore(){for(SimpleOption<?> o:new ArrayList<>(saved.keySet()))((SimpleOption<Object>)o).setValue(saved.get(o));saved.clear();boosted=false;lowTicks=0;}
 private void pick(){
  var mc=MinecraftClient.getInstance();var o=mc.options;restore();
  int cores=Runtime.getRuntime().availableProcessors();long mem=Runtime.getRuntime().maxMemory()>>20;String gpu="";
  try{gpu=String.valueOf(com.mojang.blaze3d.platform.GlDebugInfo.getRenderer()).toLowerCase();}catch(Throwable ignored){}
  boolean weakGpu=(gpu.contains("intel")&&!gpu.contains("arc"))||gpu.contains("vega 3")||gpu.contains("vega 8")||gpu.contains("radeon(tm) graphics")||gpu.contains("mx1")||gpu.contains("mx2")||gpu.contains("gt 7")||gpu.contains("gt 10");
  boolean strongGpu=gpu.contains("rtx")||gpu.contains("rx 6")||gpu.contains("rx 7")||gpu.contains("rx 9")||gpu.contains("arc")||gpu.contains("gtx 1070")||gpu.contains("gtx 1080");
  int tier=(weakGpu||cores<=4||mem<2500)?0:(strongGpu&&cores>=8&&mem>=3500)?2:1;
  int[] vd={8,12,16},sim={6,8,10},blend={0,1,2};
  o.getViewDistance().setValue(vd[tier]);o.getSimulationDistance().setValue(sim[tier]);o.getBiomeBlendRadius().setValue(blend[tier]);
  o.getGraphicsMode().setValue(tier==0?GraphicsMode.FAST:GraphicsMode.FANCY);
  o.getParticles().setValue(tier==0?ParticlesMode.MINIMAL:tier==1?ParticlesMode.DECREASED:ParticlesMode.ALL);
  o.getEntityShadows().setValue(tier>0);o.getCloudRenderMode().setValue(tier==0?CloudRenderMode.OFF:tier==1?CloudRenderMode.FAST:CloudRenderMode.FANCY);
  o.getEntityDistanceScaling().setValue(tier==0?.75:1.0);o.getMaxFps().setValue(260);o.getEnableVsync().setValue(false);
  o.write();mc.worldRenderer.reload();
  if(mc.player!=null)mc.player.sendMessage(Text.literal("Montana: настройки подобраны ("+new String[]{"слабый","средний","мощный"}[tier]+" ПК, "+cores+" потоков, "+mem+" МБ)"),false);
 }
}
