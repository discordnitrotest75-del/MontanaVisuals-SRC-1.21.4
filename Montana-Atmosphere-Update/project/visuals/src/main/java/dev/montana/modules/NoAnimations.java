package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import java.util.LinkedHashMap;
import java.util.Map;
/**
 * Turns off vanilla camera and screen animations through Minecraft's own accessibility options:
 * the FOV zoom when sprinting (also with Toggle Sprint) or under Speed, view bobbing, the damage
 * tilt, nausea/portal distortion, Darkness pulsing, lightning flashes and the enchantment glint.
 * Every value is restored when the module is turned off.
 */
public final class NoAnimations extends Module {
 private final BoolSetting sprintFov=bool("Без FOV-анимации бега и спринта",true);
 private final BoolSetting bob=bool("Без покачивания камеры",false);
 private final BoolSetting hurt=bool("Без наклона камеры от урона",true);
 private final BoolSetting distortion=bool("Без искажений (тошнота, портал)",true);
 private final BoolSetting darkness=bool("Без пульсации тьмы",true);
 private final BoolSetting lightning=bool("Без вспышек молний",true);
 private final BoolSetting glint=bool("Без блеска зачарований",false);
 public static NoAnimations I;
 private final BoolSetting fire=bool("Без огня на экране",true),totemAnim=bool("Без анимации тотема",false),pumpkin=bool("Без оверлея тыквы и снега",true),vignette=bool("Без виньетки",false);
 private final BoolSetting mergeItems=bool("Склеивать дубли предметов на земле",true),holo=bool("Скрывать дубли голограмм",true),falling=bool("Без падающих блоков",false),frames=bool("Рамки и картины только вблизи",false);
 private final NumberSetting range=num("Дальность сущностей (0 = как в игре)",0,128,8,0).suffix(" бл");
 private final Set<Integer> hidden=new HashSet<>();private int scan;
 public static boolean fire(){return I!=null&&I.isEnabled()&&I.fire.on();}
 public static boolean totem(){return I!=null&&I.isEnabled()&&I.totemAnim.on();}
 public static boolean pumpkin(){return I!=null&&I.isEnabled()&&I.pumpkin.on();}
 public static boolean vignette(){return I!=null&&I.isEnabled()&&I.vignette.on();}
 public static boolean hide(Entity e,double cx,double cy,double cz){
  var m=I;boolean boost=AutoSettings.boostActive();
  if(m==null||(!m.isEnabled()&&!boost))return false;
  var mc=MinecraftClient.getInstance();if(e==mc.player||e==mc.getCameraEntity())return false;
  if(m.hidden.contains(e.getId()))return true;
  double d2=e.squaredDistanceTo(cx,cy,cz);
  int r=boost?(m.range.i()>0?Math.min(m.range.i(),48):48):m.isEnabled()?m.range.i():0;
  if(r>0&&!(e instanceof PlayerEntity)&&d2>(double)r*r)return true;
  if(m.isEnabled()&&m.falling.on()&&e instanceof FallingBlockEntity)return true;
  if(m.isEnabled()&&m.frames.on()&&e instanceof AbstractDecorationEntity&&d2>24*24)return true;
  return false;
 }
 private void rebuild(){
  if(++scan%10!=0)return;hidden.clear();
  var w=MinecraftClient.getInstance().world;if(w==null||(!mergeItems.on()&&!holo.on()))return;
  var items=new HashMap<String,Integer>();
  for(Entity e:w.getEntities()){
   if(mergeItems.on()&&e instanceof ItemEntity it){
    ItemStack s=it.getStack();String k=Math.floor(e.getX()*2)+":"+Math.floor(e.getY()*2)+":"+Math.floor(e.getZ()*2)+":"+s.getItem()+":"+s.getComponents().hashCode();
    if(items.putIfAbsent(k,e.getId())!=null)hidden.add(e.getId());
   } else if(holo.on()&&e instanceof ArmorStandEntity as&&as.isInvisible()&&as.hasCustomName()){
    String k=Math.round(e.getX()*4)+":"+Math.round(e.getY()*4)+":"+Math.round(e.getZ()*4)+":"+as.getCustomName().getString();
    if(items.putIfAbsent(k,e.getId())!=null)hidden.add(e.getId());
   }
  }
 }
 private final Map<SimpleOption<?>,Object> saved=new LinkedHashMap<>(),applied=new LinkedHashMap<>();
 public NoAnimations(){super("No Render","Убирает лишнее: анимации камеры, огонь и тотем на экране, дубли предметов и голограмм, дальние сущности. Работает вместе с Auto Settings",Category.UTILITIES,"eye-off");I=this;}
 @Override public void onTick(){
  rebuild();
  var o=MinecraftClient.getInstance().options;
  toggle(sprintFov.on(),o.getFovEffectScale(),0.0);
  toggle(bob.on(),o.getBobView(),false);
  toggle(hurt.on(),o.getDamageTiltStrength(),0.0);
  toggle(distortion.on(),o.getDistortionEffectScale(),0.0);
  toggle(darkness.on(),o.getDarknessEffectScale(),0.0);
  toggle(lightning.on(),o.getHideLightningFlashes(),true);
  toggle(glint.on(),o.getGlintStrength(),0.0);
 }
 @Override public void onDisable(){hidden.clear();for(SimpleOption<?> option:new ArrayList<>(saved.keySet()))undo(option);saved.clear();applied.clear();}
 private <T> void toggle(boolean on,SimpleOption<T> option,T value){
  if(!on){undo(option);return;}
  Object mine=applied.get(option);
  if(mine!=null&&!mine.equals(option.getValue()))saved.put(option,option.getValue());
  if(!saved.containsKey(option))saved.put(option,option.getValue());
  if(!value.equals(option.getValue()))option.setValue(value);
  applied.put(option,option.getValue());
 }
 @SuppressWarnings("unchecked")
 private void undo(SimpleOption<?> option){
  if(!saved.containsKey(option))return;
  SimpleOption<Object> o=(SimpleOption<Object>)option;
  Object mine=applied.get(option);
  if(mine==null||mine.equals(o.getValue()))o.setValue(saved.get(option));
  saved.remove(option);applied.remove(option);
 }
}
