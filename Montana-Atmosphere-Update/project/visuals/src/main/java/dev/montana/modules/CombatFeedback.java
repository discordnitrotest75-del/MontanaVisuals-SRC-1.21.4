package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
/** Cosmetic feedback only. The marker denotes an attack attempt, not server-confirmed damage. */
public final class CombatFeedback extends Module {
 private final BoolSetting marker=bool("Маркер попытки удара",true),damage=bool("Подсветка получения урона",true);
 private final NumberSetting duration=num("Длительность маркера",.1,1,.05,.35).suffix("с"), strength=num("Яркость урона",0,.6,.05,.2);
 private final ColorSetting markerColor=color("Цвет маркера",ColorSetting.Mode.CUSTOM,0xffa4dcff),damageColor=color("Цвет урона",ColorSetting.Mode.CUSTOM,0xffff525c);
 private long attackedAt;
 public CombatFeedback(){super("Combat Feedback","Визуальный маркер атаки и подсветка урона",Category.VISUALS,"crosshair");duration.visibleIf(marker::on);markerColor.visibleIf(marker::on);strength.visibleIf(damage::on);damageColor.visibleIf(damage::on);}
 @Override public void onAttack(Entity target){if(target instanceof LivingEntity)attackedAt=System.nanoTime();}
 @Override public void onDisable(){attackedAt=0;}
 @Override public void onRender2D(float dt){
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.currentScreen!=null)return;float w=R2D.width(),h=R2D.height();
  if(damage.on()&&mc.player.hurtTime>0){float a=Math.min(1,mc.player.hurtTime/10f)*strength.f();int c=Colors.withAlphaF(damageColor.get(),a),clear=Colors.withAlphaF(damageColor.get(),0);float edge=Math.min(w,h)*.18f;R2D.rectV(0,0,w,edge,0,c,clear);R2D.rectV(0,h-edge,w,edge,0,clear,c);R2D.rectH(0,edge,edge,h-2*edge,0,c,clear);R2D.rectH(w-edge,edge,edge,h-2*edge,0,clear,c);}
  if(marker.on()&&attackedAt!=0){float elapsed=(System.nanoTime()-attackedAt)/1e9f, a=1-elapsed/duration.f();if(a>0){float cx=w/2,cy=h/2,gap=8,len=5;int color=Colors.mulAlpha(markerColor.get(),a);for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1})R2D.line(cx+sx*gap,cy+sy*gap,cx+sx*(gap+len),cy+sy*(gap+len),1.5f,color);}}
 }
}
