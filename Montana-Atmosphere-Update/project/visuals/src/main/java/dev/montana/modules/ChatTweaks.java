package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
/** Улучшенный чат: время сообщений, склейка повторов (x2), длинная история. */
public final class ChatTweaks extends Module {
 public static ChatTweaks I;
 private static final DateTimeFormatter HM=DateTimeFormatter.ofPattern("HH:mm"),HMS=DateTimeFormatter.ofPattern("HH:mm:ss");
 public final BoolSetting timestamps=bool("Время сообщений",true);
 public final BoolSetting seconds=bool("С секундами",false);
 public final BoolSetting stack=bool("Склеивать повторы (x2)",true);
 public final NumberSetting history=num("История чата",100,2000,50,500);
 private String lastRaw;private Text lastDecorated;private int repeats=1;
 public ChatTweaks(){super("Better Chat","Время сообщений, склейка повторов и длинная история чата",Category.VISUALS,"message-square");I=this;seconds.visibleIf(timestamps::on);}
 public static boolean on(){return I!=null&&I.isEnabled();}
 public void onDisable(){resetRepeat();}
 public void resetRepeat(){lastRaw=null;lastDecorated=null;repeats=1;}
 public boolean isLast(Text message){return message==lastDecorated;}
 /** @return true when the message repeats the previous one (caller removes the old line). */
 public boolean isRepeat(Text message){
  String raw=message.getString();
  if(stack.on()&&raw.equals(lastRaw)){repeats++;return true;}
  lastRaw=raw;repeats=1;return false;
 }
 public Text decorate(Text message,boolean repeat){
  MutableText out=Text.empty();
  if(timestamps.on())out.append(Text.literal("["+LocalTime.now().format(seconds.on()?HMS:HM)+"] ").formatted(Formatting.DARK_GRAY));
  out.append(message);
  if(repeat)out.append(Text.literal(" (x"+repeats+")").formatted(Formatting.GRAY));
  lastDecorated=out;return out;
 }
}
