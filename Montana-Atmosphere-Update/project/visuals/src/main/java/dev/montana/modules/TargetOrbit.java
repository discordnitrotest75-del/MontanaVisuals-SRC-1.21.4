package dev.montana.modules;
import dev.montana.Montana;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.OrbitMath;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
/** Depth-tested decorative orbit on a target already under the crosshair or manually hit. */
public final class TargetOrbit extends Module {
 private final ColorSetting color=color("Цвет орбиты",ColorSetting.Mode.CUSTOM,0xff9fdcff);
 private final NumberSetting speed=num("Скорость вращения",.1,3,.1,1),width=num("Толщина кольца",.01,.08,.005,.025),size=num("Размер",.7,1.8,.05,1);
 private final BoolSetting glow=bool("Мягкое свечение",true);
 private LivingEntity target;private long until;private float fade;
 public TargetOrbit(){super("Target Orbit","Декоративная орбита видимой цели. Не определяет лучшую точку удара и не изменяет прицел",Category.VISUALS,"target");}
 @Override public void onAttack(net.minecraft.entity.Entity e){if(e instanceof LivingEntity l){target=l;until=System.nanoTime()+1_500_000_000L;}}
 @Override public void onDisable(){target=null;fade=0;until=0;}
 @Override public void onRender3D(float td){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){onDisable();return;}
  if(mc.targetedEntity instanceof LivingEntity l){target=l;until=System.nanoTime()+300_000_000L;}
  if(target==null||target.getWorld()!=mc.world||!target.isAlive()||target.isRemoved()||target.isInvisibleTo(mc.player)||!mc.player.canSee(target)){target=null;fade=0;return;}
  boolean active=System.nanoTime()<until;fade=Anim.to(fade,active?1:0,10);if(fade<.005f){if(!active)target=null;return;}
  var p=target.getLerpedPos(td);double a=OrbitMath.phase(Montana.time(),speed.d()),r=(target.getWidth()*.65+.18)*size.d();double y=p.y+OrbitMath.height(a,target.getHeight());
  int old=W3D.blend;boolean solid=W3D.solid;W3D.blend=W3D.ADD;W3D.solid=false;
  try{int c=Colors.mulAlpha(color.get(),fade*.8f);if(glow.on())W3D.ringH(p.x,y,p.z,r,width.f()*3.5f,64,a,Colors.mulAlpha(c,.13f));
   W3D.ringH(p.x,y,p.z,r,width.f(),64,a,c);
   W3D.ringH(p.x,y+.003,p.z,r+.012,width.f()*.6f,64,a,c,Colors.mulAlpha(c,0),0,.28);
   double x=p.x+Math.cos(a)*r,z=p.z+Math.sin(a)*r;W3D.sprite(x,y,z,.075f,Colors.mulAlpha(c,.9f));
  }finally{W3D.blend=old;W3D.solid=solid;}
 }
}
