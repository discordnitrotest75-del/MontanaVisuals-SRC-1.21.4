package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
/**
 * Real FPS boost. Switches the Minecraft options that cost the most frame time and restores the
 * player's own values when it is turned off (an option the player changes by hand while the boost
 * is on is left alone). Montana's heavy effects drop to a light budget at the same time through
 * Optimization.fxScale() and Optimization.lowQuality(): in-game HUD blur, sky shader, puddle
 * reflections, snow cover distance and particle counts.
 */
public final class HighFps extends Module {
 public static HighFps I;
 private final ModeSetting level=mode("Сила буста","Сильный","Мягкий","Сильный","Максимум");
 private final BoolSetting vanilla=bool("Меньше частиц Minecraft",true);
 private final BoolSetting clouds=bool("Без облаков",true);
 private final BoolSetting shadows=bool("Без теней существ",true);
 private final BoolSetting fast=bool("Быстрая графика",true);
 private final BoolSetting cap=bool("Ограничить дальность",true);
 private final NumberSetting chunks=num("Дальность, чанков",4,16,1,10);
 private final BoolSetting unlock=bool("Без лимита FPS и VSync",true);
 private final Map<SimpleOption<?>,Object> saved=new LinkedHashMap<>(),applied=new LinkedHashMap<>();
 private final Set<SimpleOption<?>> userOwned=new HashSet<>();
 public HighFps(){super("High FPS Mode","Реальный буст FPS: быстрая графика, без облаков и теней, меньше частиц, лимит дальности и лёгкие эффекты Montana. Всё возвращается при выключении",Category.UTILITIES,"gauge");I=this;}
 public static boolean active(){return I!=null&&I.isEnabled();}
 public static boolean soft(){return active()&&I.level.is("Мягкий");}
 public static boolean max(){return active()&&I.level.is("Максимум");}
 public static String fpsLabel(int real){return real+" FPS";}
 @Override public void onTick(){
  var mc=MinecraftClient.getInstance();
  if(mc.player==null||mc.world==null){restoreAll();return;}
  var o=mc.options;boolean soft=level.is("Мягкий"),maxi=level.is("Максимум");
  if(vanilla.on())set(o.getParticles(),soft?ParticlesMode.DECREASED:ParticlesMode.MINIMAL);else undo(o.getParticles());
  if(clouds.on())set(o.getCloudRenderMode(),CloudRenderMode.OFF);else undo(o.getCloudRenderMode());
  if(shadows.on())set(o.getEntityShadows(),false);else undo(o.getEntityShadows());
  if(fast.on()&&!soft)set(o.getGraphicsMode(),GraphicsMode.FAST);else undo(o.getGraphicsMode());
  if(soft)undo(o.getBiomeBlendRadius());else set(o.getBiomeBlendRadius(),maxi?0:1);
  if(soft)undo(o.getEntityDistanceScaling());else set(o.getEntityDistanceScaling(),maxi?.5:.75);
  if(cap.on()){var vd=o.getViewDistance();int base=saved.containsKey(vd)?(Integer)saved.get(vd):vd.getValue();int limit=maxi?Math.min(chunks.i(),6):chunks.i();set(vd,Math.min(base,limit));}else undo(o.getViewDistance());
  if(unlock.on()){set(o.getMaxFps(),260);set(o.getEnableVsync(),false);}else{undo(o.getMaxFps());undo(o.getEnableVsync());}
 }
 @Override public void onDisable(){restoreAll();}
 private <T> void set(SimpleOption<T> option,T value){
  if(userOwned.contains(option))return;
  Object mine=applied.get(option);
  if(mine!=null&&!mine.equals(option.getValue())){userOwned.add(option);saved.remove(option);applied.remove(option);return;}
  if(!saved.containsKey(option))saved.put(option,option.getValue());
  if(!value.equals(option.getValue()))option.setValue(value);
  applied.put(option,option.getValue());
 }
 @SuppressWarnings("unchecked")
 private void undo(SimpleOption<?> option){
  userOwned.remove(option);
  if(!saved.containsKey(option))return;
  SimpleOption<Object> o=(SimpleOption<Object>)option;
  Object mine=applied.get(option);
  if(mine==null||mine.equals(o.getValue()))o.setValue(saved.get(option));
  saved.remove(option);applied.remove(option);
 }
 private void restoreAll(){for(SimpleOption<?> option:new ArrayList<>(saved.keySet()))undo(option);saved.clear();applied.clear();userOwned.clear();}
}
