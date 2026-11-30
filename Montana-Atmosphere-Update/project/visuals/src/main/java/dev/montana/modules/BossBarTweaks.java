package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
/** Настройка босс-бара: масштаб, положение, скрытие. */
public final class BossBarTweaks extends Module {
 public static BossBarTweaks I;
 public final BoolSetting hide=bool("Скрыть босс-бар",false);
 public final NumberSetting scale=num("Масштаб",.4,1.5,.05,.8);
 public final NumberSetting offsetY=num("Смещение вниз",-10,200,1,0);
 public BossBarTweaks(){super("Boss Bar","Масштаб, положение и скрытие босс-бара",Category.VISUALS,"crown");I=this;scale.visibleIf(()->!hide.on());offsetY.visibleIf(()->!hide.on());}
 public static boolean on(){return I!=null&&I.isEnabled();}
}
