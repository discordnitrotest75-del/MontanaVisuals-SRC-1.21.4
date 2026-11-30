package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.Notifications;
import net.minecraft.client.MinecraftClient;
import java.util.*;
public final class EffectNotify extends Module {
 final NumberSetting warn=num("Предупредить за (сек)",1,60,1,10);final BoolSetting onGain=bool("При получении",true),onExpire=bool("Перед окончанием",true);
 final Set<String> known=new HashSet<>(),warned=new HashSet<>();
 public EffectNotify(){super("Effect Notify","Уведомления об эффектах зелий",Category.HUD,"bell");}
 public void onTick(){var p=MinecraftClient.getInstance().player;if(p==null){known.clear();warned.clear();return;}Set<String> now=new HashSet<>();for(var e:p.getStatusEffects()){String id=e.getEffectType().getIdAsString();String name=e.getEffectType().value().getName().getString();now.add(id);if(!known.contains(id)&&onGain.on())Notifications.add("Эффект: "+name);int secs=e.getDuration()/20;if(e.getDuration()>0&&secs<=warn.i()&&onExpire.on()&&warned.add(id))Notifications.add(name+" закончится через "+Math.max(1,secs)+" с");if(secs>warn.i()+1)warned.remove(id);}warned.retainAll(now);known.clear();known.addAll(now);}
}
