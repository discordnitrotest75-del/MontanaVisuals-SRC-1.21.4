package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Colors;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import java.util.IdentityHashMap;
/** Damage overlay, independent from Hit Effects; never replaces the base skin buffer. */
public final class HitColor extends Module {
 public static HitColor I;
 private final ModeSetting target=mode("Область","Модель и броня","Модель и броня","Только модель","Только броня");
 private final ModeSetting style=mode("Режим","Цветная заливка","Цветная заливка","Тонирование текстуры");
 private final ColorSetting tint=color("Цвет");
 private final NumberSetting opacity=num("Непрозрачность",.05,1,.05,.55),duration=num("Длительность",.1,1.5,.05,.4);
 private final java.util.Map<LivingEntity,Long> hits=new IdentityHashMap<>();
 public HitColor(){super("Hit Color","Отдельная подсветка модели и брони при ударе",Category.VISUALS,"palette");I=this;}
 @Override public void onAttack(Entity e){if(e instanceof LivingEntity l){if(hits.size()>=64)hits.clear();hits.put(l,System.nanoTime());}}
 @Override public void onTick(){long now=System.nanoTime();hits.entrySet().removeIf(e->!e.getKey().isAlive()||now-e.getValue()>duration.d()*1e9);}
 @Override public void onDisable(){hits.clear();}
 public int value(LivingEntity e){if(!isEnabled())return 0;Long at=hits.get(e);if(at==null)return 0;double t=(System.nanoTime()-at)/(duration.d()*1e9);if(t<0||t>=1)return 0;
  float envelope=(float)(Math.min(1,t/.08)*(1-t)*(1-t));int c=tint.get();return Colors.withAlphaF(c,opacity.f()*envelope*((c>>>24)/255f));}
 public boolean body(){return isEnabled()&&!target.is("Только броня");}
 public boolean armor(){return isEnabled()&&!target.is("Только модель");}
 public boolean flat(){return style.is("Цветная заливка");}
}
