package dev.montana.util;
import dev.montana.core.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import java.util.*;
public final class Tracker {
 private static final Map<Integer,Long> attacked=new HashMap<>();
 private static final Set<Integer> dead=new HashSet<>();
 private static boolean wasGround; public static Entity target; public static long lastAttack,lastCombat; private static float lastHealth=-1;
 public static void onAttack(Entity e){target=e;lastAttack=System.currentTimeMillis();lastCombat=lastAttack;attacked.put(e.getId(),lastAttack);}
 public static void tick(MinecraftClient mc){if(mc.player==null||mc.world==null){dead.clear();attacked.clear();target=null;wasGround=false;lastHealth=-1;return;}
 float hp=mc.player.getHealth();if(lastHealth>=0&&hp<lastHealth)lastCombat=System.currentTimeMillis();lastHealth=hp;
 boolean ground=mc.player.isOnGround();if(wasGround&&!ground&&mc.player.getVelocity().y>0.05)ModuleManager.all().forEach(m->{if(m.isEnabled())m.onJump();});wasGround=ground;
 if(ModuleManager.get("Kill Effect")!=null&&ModuleManager.get("Kill Effect").isEnabled()) for(Entity e:mc.world.getEntities()) if(e instanceof LivingEntity l && l.isDead() && dead.add(e.getId())){boolean ours=System.currentTimeMillis()-attacked.getOrDefault(e.getId(),0L)<10000;ModuleManager.all().forEach(m->{if(m.isEnabled())m.onDeath(l,ours);});}
 attacked.entrySet().removeIf(e->System.currentTimeMillis()-e.getValue()>15000);if(dead.size()>1000)dead.clear();}
}
