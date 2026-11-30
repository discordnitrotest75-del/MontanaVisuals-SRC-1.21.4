package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.Notifications;
import net.minecraft.client.MinecraftClient;
import java.util.HashSet;
import java.util.Set;
/** Warns once per equipped item when it crosses the configured durability threshold. */
public final class ArmorAlert extends Module {
 private final NumberSetting threshold=num("Порог прочности (%)",5,50,1,20);
 private final Set<String> warned=new HashSet<>();private int tick;
 public ArmorAlert(){super("Armor Alert","Предупреждение об износе надетой брони",Category.HUD,"shield");}
 @Override public void onDisable(){warned.clear();tick=0;}
 @Override public void onTick(){
  var p=MinecraftClient.getInstance().player;if(p==null){warned.clear();return;}if(++tick%20!=0)return;Set<String> low=new HashSet<>();int slot=0;
  for(var stack:p.getArmorItems()) {String id=(slot++)+":"+stack.getItem();if(stack.isEmpty()||!stack.isDamageable())continue;int pct=Math.max(0,Math.round(100f*(stack.getMaxDamage()-stack.getDamage())/stack.getMaxDamage()));
   if(pct<=threshold.i()){low.add(id);if(warned.add(id))Notifications.add("Прочность: "+stack.getName().getString()+" — "+pct+"%");}}
  warned.retainAll(low);
 }
}
