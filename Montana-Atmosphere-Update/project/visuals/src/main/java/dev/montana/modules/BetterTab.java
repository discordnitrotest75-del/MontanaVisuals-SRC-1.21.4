package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
/** Улучшенный TAB (по мотивам Better Tab / Better Tab Info): числовой пинг, больше игроков, подсветка своего ника. */
public final class BetterTab extends Module {
 public static BetterTab I;
 public final BoolSetting numericPing=bool("Пинг цифрами",true);
 public final BoolSetting coloredPing=bool("Цвет по пингу",true);
 public final BoolSetting msSuffix=bool("Приписка ms",true);
 public final NumberSetting maxPlayers=num("Макс. игроков",20,500,10,160);
 public final BoolSetting highlightSelf=bool("Подсветить свой ник",true);
 public final ColorSetting selfColor=color("Цвет своего ника",ColorSetting.Mode.CUSTOM,0xff7cc8ff);
 public BetterTab(){super("Better Tab","Пинг цифрами, больше игроков и подсветка ника в TAB",Category.VISUALS,"users");I=this;
  coloredPing.visibleIf(numericPing::on);msSuffix.visibleIf(numericPing::on);selfColor.visibleIf(highlightSelf::on);}
 public static boolean on(){return I!=null&&I.isEnabled();}
 public static String pingText(int ms){if(ms<0)return "?";return I.msSuffix.on()?ms+"ms":String.valueOf(ms);}
 public static int pingColor(int ms){
  if(!I.coloredPing.on())return 0xffd8dee9;
  if(ms<0)return 0xff8a93a3;if(ms<60)return 0xff5ee07a;if(ms<120)return 0xffb6e05e;if(ms<200)return 0xffffd65a;if(ms<350)return 0xffff9a4a;return 0xffff5a5a;
 }
 /** Extra pixels per column so the number fits instead of the 10px icon. */
 public static int extraWidth(){return on()&&I.numericPing.on()?(I.msSuffix.on()?24:14):0;}
}
