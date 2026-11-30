package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.Puddles;
import net.minecraft.client.MinecraftClient;
/** Cosmetic surface pass. Reuses the existing bounded SSR renderer, independently of rain. */
public final class WetFloor extends Module {
 public static WetFloor I;
 private final Puddles surfaces=new Puddles();
 private final ModeSetting weather=mode("Когда показывать","Всегда","Всегда","Во время дождя");
 private final ModeSetting quality=mode("Качество","Сбалансированное","Экономное","Сбалансированное","Высокое");
 private final NumberSetting radius=num("Радиус поверхности",4,24,1,12).suffix(" блоков");
 private final NumberSetting strength=num("Влажность",.05,1,.05,.65),reflection=num("Отражение",0,1.5,.05,.75),opacity=num("Непрозрачность",.05,.85,.05,.45);
 private final NumberSetting puddles=num("Покрытие лужами",0,1,.05,.35),ripples=num("Рябь",0,1,.05,.2);
 private final ColorSetting tint=color("Оттенок",ColorSetting.Mode.CUSTOM,0xffb5d9f2);
 private final BoolSetting water=bool("Отражения на воде",true),covered=bool("Поверхности под крышей",true);
 public WetFloor(){super("Wet Floor","Отдельная мокрая поверхность: SSR только для видимого кадра; при включении управляет отражениями вместо Rain",Category.VISUALS,"droplet");I=this;tint.set(0xffb5d9f2);covered.visibleIf(()->weather.index()==0);
  button("Пресет: холодный глянец",()->{strength.set(.65);reflection.set(.75);opacity.set(.45);puddles.set(.35);ripples.set(.2);});
  button("Пресет: мягкая влажность",()->{strength.set(.3);reflection.set(.35);opacity.set(.25);puddles.set(.15);ripples.set(.1);});
 }
 public static boolean active(){return I!=null&&I.isEnabled();}
 @Override public void onEnable(){surfaces.clear();}
 @Override public void onDisable(){surfaces.clear();}
 public void release(){surfaces.close();}
 @Override public void onTick(){var mc=MinecraftClient.getInstance();if(mc.world==null||mc.player==null){surfaces.clear();return;}if(!mc.isPaused())surfaces.tick(mc.world,radius.i(),weather.index()==0,water.on(),covered.on());}
 @Override public void onRender3D(float td){var mc=MinecraftClient.getInstance();if(mc.world==null||mc.player==null)return;
  surfaces.rayBudget(quality.index()==0?9:quality.index()==2&&!Optimization.lowQuality()?36:18);
  surfaces.render(puddles.f(),opacity.f(),reflection.f(),ripples.f(),.3f,radius.i(),quality.index()==2&&!Optimization.lowQuality(),tint.get(),strength.f(),1,2,true);
 }
}
