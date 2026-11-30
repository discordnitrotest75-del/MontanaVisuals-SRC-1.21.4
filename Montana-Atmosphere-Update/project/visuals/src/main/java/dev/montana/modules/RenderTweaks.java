package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
public final class RenderTweaks extends Module {
 public static RenderTweaks I;
 public final BoolSetting hurt=bool("Убрать тряску урона",true),totem=bool("Убрать анимацию тотема",false),fire=bool("Убрать огонь",false),scoreboard=bool("Убрать scoreboard",false),bossbar=bool("Убрать bossbar",false);
 public final BoolSetting lowFire=bool("Низкий огонь",false);
 public final NumberSetting fireOffset=num("Опустить огонь",0,1,.05,.45);
 public RenderTweaks(){super("Render Tweaks","Скрыть отдельные эффекты",Category.VISUALS,"sliders-horizontal");I=this;fireOffset.visibleIf(lowFire::on);}
 public static boolean on(BoolSetting s){return I!=null&&I.isEnabled()&&s.on();}
}
