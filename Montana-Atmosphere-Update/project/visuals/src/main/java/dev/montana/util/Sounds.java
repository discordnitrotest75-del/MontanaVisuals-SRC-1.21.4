package dev.montana.util;
import dev.montana.modules.ThemeModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
public final class Sounds {
 private static final java.util.Map<String,Long> LAST=new java.util.concurrent.ConcurrentHashMap<>();
 public static final String TOGGLE_ON="ui_toggle_on",TOGGLE_OFF="ui_toggle_off";
 public static void play(String id,float pitch){try{long now=System.nanoTime();long gap=id.contains("hover")?100_000_000L:id.contains("slider")?65_000_000L:25_000_000L;Long before=LAST.get(id);if(before!=null&&now-before<gap)return;LAST.put(id,now);ThemeModule t=ThemeModule.I;if(t!=null&&(!t.sounds.on()||(id.contains("hover")&&!t.hoverSounds.on())))return;var sound=SoundEvent.of(Identifier.of("montana",id));MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound,Math.max(.85f,Math.min(1.1f,pitch)),(t==null?0.2f:Math.min(.35f,t.volume.f()))*(id.equals("ui_close")?.55f:1f)));}catch(Throwable ignored){}}
}
