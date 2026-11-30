package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

/** First-person swing transforms; changes are visual and only affect the local player. */
public final class SwingAnimation extends Module {
 public static SwingAnimation I;
 private final ModeSetting preset=mode("Пресет","Пользовательский","Пользовательский","1.7","Плавная","Удар вниз");
 private final ModeSetting easing=mode("Плавность","Ванильная","Ванильная","Линейная","Плавная","Ускорение","Замедление");
 private final NumberSetting duration=num("Длительность (тики)",3,20,1,6),x=num("Смещение X",-1,1,.01,0),y=num("Смещение Y",-1,1,.01,0),z=num("Смещение Z",-1,1,.01,0),rx=num("Поворот X",-180,180,1,0),ry=num("Поворот Y",-180,180,1,0),rz=num("Поворот Z",-180,180,1,0),scale=num("Размер",.3,2,.01,1);
 private final ModeSetting rotation=mode("Вращение в пространстве","Обычное","Обычное","Полный оборот","Орбита","Восьмёрка");
 private final NumberSetting turns=num("Количество оборотов",.25,3,.25,1),orbit=num("Радиус вращения",0,.5,.01,.10);
 public SwingAnimation(){super("Swing Animation","Пресеты и настройка анимации удара",Category.VISUALS,"hand");I=this;}
 public static int duration(int vanilla){return I!=null&&I.isEnabled()?I.duration.i():vanilla;}
 public static float progress(float v){var s=I;if(s==null||!s.isEnabled())return v;v=Math.max(0,Math.min(1,v));return switch(s.easing.get()){case "Плавная"->v*v*(3-2*v);case "Ускорение"->v*v;case "Замедление"->1-(1-v)*(1-v);default->v;};}
 public static void apply(MatrixStack m,Hand hand,float progress){var s=I;if(s==null||!s.isEnabled())return;float side=hand==Hand.MAIN_HAND?1:-1;float a=(float)Math.sin(Math.PI*Math.max(0,Math.min(1,progress)));float x=s.x.f(),y=s.y.f(),z=s.z.f(),rx=s.rx.f(),ry=s.ry.f(),rz=s.rz.f();
  switch(s.preset.get()){
   case "1.7"->{x-=.08f;y+=.04f;z-=.08f;rx-=24;ry+=18;rz-=35;}
   case "Плавная"->{y+=.06f;z-=.04f;rx-=14;rz-=12;}
   case "Удар вниз"->{y-=.14f;z-=.12f;rx-=55;rz-=12;}
  }
  float phase=(float)(Math.PI*2*progress*s.turns.d());
  if(s.rotation.is("Полный оборот"))rz+=360*s.turns.f()*progress/Math.max(.001f,a);
  if(s.rotation.is("Орбита")||s.rotation.is("Восьмёрка")){
   m.translate(Math.sin(phase)*s.orbit.d()*a,Math.sin(phase*(s.rotation.is("Восьмёрка")?2:1))*s.orbit.d()*a,0);
   ry+=35*(float)Math.sin(phase);rz+=30*(float)Math.cos(phase);
  }
  m.translate(x*side*a,y*a,z*a);m.multiply(new Quaternionf().rotateXYZ((float)Math.toRadians(rx*a),(float)Math.toRadians(ry*side*a),(float)Math.toRadians(rz*side*a)));float size=s.scale.f();m.scale(size,size,size);
 }
}
