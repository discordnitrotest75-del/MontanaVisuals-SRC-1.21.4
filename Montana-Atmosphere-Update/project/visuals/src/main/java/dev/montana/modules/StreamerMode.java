package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
/** Partial on-screen privacy controls; never claims to conceal every mod or screen. */
public final class StreamerMode extends Module {
 public static StreamerMode I;
 private final BoolSetting coords=bool("Скрыть координаты Montana",true),server=bool("Скрыть IP в Montana",true),name=bool("Скрыть имя в островке",true),chat=bool("Скрыть чат",true),tab=bool("Скрыть TAB",true),scoreboard=bool("Скрыть Scoreboard",true);
 public StreamerMode(){super("Streamer Mode","Скрывает выбранные элементы интерфейса во время трансляции",Category.UTILITIES,"eye");I=this;}
 public static boolean hideWidget(String name){return I!=null&&I.isEnabled()&&((name.equals("Coordinates")&&I.coords.on())||(name.equals("Server IP")&&I.server.on()));}
 public static boolean hideName(){return I!=null&&I.isEnabled()&&I.name.on();}
 public static boolean hideChat(){return I!=null&&I.isEnabled()&&I.chat.on();}
 public static boolean hideTab(){return I!=null&&I.isEnabled()&&I.tab.on();}
 public static boolean hideScoreboard(){return I!=null&&I.isEnabled()&&I.scoreboard.on();}
}
