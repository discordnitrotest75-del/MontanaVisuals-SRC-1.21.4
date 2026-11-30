package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
/** Настройка scoreboard (по мотивам Custom Scoreboard / Scoreboard Overhaul). */
public final class ScoreboardTweaks extends Module {
 public static ScoreboardTweaks I;
 public final BoolSetting hide=bool("Скрыть scoreboard",false);
 public final BoolSetting hideNumbers=bool("Убрать красные цифры",false);
 public final NumberSetting scale=num("Масштаб",.4,1.5,.05,1);
 public final NumberSetting offsetX=num("Смещение по X",-400,400,1,0);
 public final NumberSetting offsetY=num("Смещение по высоте",-200,200,1,0);
 public final NumberSetting background=num("Прозрачность фона",0,1,.05,.3);
 public final BoolSetting autoHide=bool("Показывать только с TAB",false);
 public ScoreboardTweaks(){super("Scoreboard","Локально скрыть, переместить и изменить размер scoreboard",Category.VISUALS,"list");I=this;}
 public static boolean on(){return I!=null&&I.isEnabled();}
 public static int backgroundColor(int vanilla){int a=Math.round(I.background.f()*255);return (a<<24)|(vanilla&0xffffff);}
}
