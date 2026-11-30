package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Anim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;

/** Optional entrance motion for the actual vanilla tab list and chat. */
public final class InterfaceAnimations extends Module {
 public static InterfaceAnimations I;
 public final BoolSetting tab=bool("Список игроков",true), chat=bool("Чат",true);
 public final NumberSetting duration=num("Длительность",.1,1.5,.05,.35).suffix("с"), tabScale=num("Масштаб Tab",.5,1.2,.05,.85);
 private boolean tabOpen,chatOpen;
 private long tabAt,chatAt;
 public InterfaceAnimations(){super("Animations","Плавное появление TAB и чата",Category.VISUALS,"sparkles");I=this;}
 @Override public void onTick(){
  var mc=MinecraftClient.getInstance();
  boolean nextTab=mc.player!=null && mc.currentScreen==null && mc.options.playerListKey.isPressed();
  boolean nextChat=mc.player!=null && mc.currentScreen instanceof ChatScreen;
  long now=System.nanoTime();
  if(nextTab&&!tabOpen)tabAt=now;
  if(nextChat&&!chatOpen)chatAt=now;
  tabOpen=nextTab;chatOpen=nextChat;
 }
 @Override public void onDisable(){tabOpen=chatOpen=false;}
 private float remaining(long started){if(started==0)return 0;return 1f-Anim.easeOutCubic((System.nanoTime()-started)/(duration.f()*1_000_000_000f));}
 public float tabScale(){return isEnabled()?tabScale.f():1f;}
 public float tabOffset(){return isEnabled()&&tab.on()&&tabOpen ? -18*remaining(tabAt) : 0;}
 public float chatOffset(){return isEnabled()&&chat.on()&&chatOpen ? 15*remaining(chatAt) : 0;}
}
