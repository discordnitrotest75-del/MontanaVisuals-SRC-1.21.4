package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/**
 * Shows the real bounding boxes of nearby visible mobs and players, like vanilla F3+B.
 * Depth-tested (blocks hide the lines), only for entities in direct line of sight,
 * and it never changes collision, reach or combat.
 */
public final class HitboxVisualizer extends Module {
 private final ColorSetting color=color("Цвет",ColorSetting.Mode.CUSTOM,0xffb6d5ff);
 private final NumberSetting width=num("Толщина",.005,.08,.005,.015),range=num("Радиус",4,64,1,24);
 public HitboxVisualizer(){super("Hitbox Customizer","Контуры реальных границ видимых существ, без изменения механики",Category.VISUALS,"box");}
 @Override public void onRender3D(float td){
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null)return;
  double r2=range.d()*range.d();int n=0;
  for(var e:mc.world.getEntities()){
   if(n>=64)break;
   if(!(e instanceof LivingEntity)||e==mc.player||!e.isAlive()||e.isInvisibleTo(mc.player)||e.squaredDistanceTo(mc.player)>r2||!mc.player.canSee(e))continue;
   var b=e.getBoundingBox();var p=e.getLerpedPos(td);double dx=p.x-e.getX(),dy=p.y-e.getY(),dz=p.z-e.getZ();
   W3D.boxEdges(b.minX+dx,b.minY+dy,b.minZ+dz,b.maxX+dx,b.maxY+dy,b.maxZ+dz,width.f(),color.get());n++;
  }
 }
}
