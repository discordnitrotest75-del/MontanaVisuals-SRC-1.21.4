package dev.montana.modules;
import dev.montana.core.Category;
import dev.montana.core.Module;
import dev.montana.core.BoolSetting;
import com.google.gson.JsonElement;
import net.minecraft.client.MinecraftClient;
import dev.montana.mixin.AbstractSoundInstanceAccessor;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.util.Identifier;
import java.util.Map;
/** Switches selected one-shot vanilla sounds to user-supplied audio, without reloading resource packs. */
public final class ArchiveSounds extends Module {
 private static ArchiveSounds I;
 private static final Map<String,String> EVENTS=Map.ofEntries(
  java.util.Map.entry("block.grass.step", "userpack_0"),
  java.util.Map.entry("block.grass.fall", "userpack_1"),
  java.util.Map.entry("block.grass.break", "userpack_2"),
  java.util.Map.entry("block.grass.hit", "userpack_3"),
  java.util.Map.entry("block.grass.place", "userpack_4"),
  java.util.Map.entry("block.gravel.step", "userpack_5"),
  java.util.Map.entry("block.gravel.fall", "userpack_6"),
  java.util.Map.entry("block.gravel.break", "userpack_7"),
  java.util.Map.entry("block.gravel.hit", "userpack_8"),
  java.util.Map.entry("block.gravel.place", "userpack_9"),
  java.util.Map.entry("block.sand.step", "userpack_10"),
  java.util.Map.entry("block.sand.fall", "userpack_11"),
  java.util.Map.entry("block.sand.break", "userpack_12"),
  java.util.Map.entry("block.sand.hit", "userpack_13"),
  java.util.Map.entry("block.sand.place", "userpack_14"),
  java.util.Map.entry("block.snow.step", "userpack_15"),
  java.util.Map.entry("block.snow.fall", "userpack_16"),
  java.util.Map.entry("block.snow.break", "userpack_17"),
  java.util.Map.entry("block.snow.hit", "userpack_18"),
  java.util.Map.entry("block.snow.place", "userpack_19"),
  java.util.Map.entry("block.stone.step", "userpack_20"),
  java.util.Map.entry("block.stone.fall", "userpack_21"),
  java.util.Map.entry("block.stone.break", "userpack_22"),
  java.util.Map.entry("block.stone.hit", "userpack_23"),
  java.util.Map.entry("block.stone.place", "userpack_24"),
  java.util.Map.entry("block.wood.step", "userpack_25"),
  java.util.Map.entry("block.wood.fall", "userpack_26"),
  java.util.Map.entry("block.wood.break", "userpack_27"),
  java.util.Map.entry("block.wood.hit", "userpack_28"),
  java.util.Map.entry("block.wood.place", "userpack_29"),
  java.util.Map.entry("block.ladder.step", "userpack_30"),
  java.util.Map.entry("entity.player.hurt_on_fire", "userpack_37"),
  java.util.Map.entry("entity.arrow.shoot", "userpack_38"),
  java.util.Map.entry("entity.arrow.hit", "userpack_39"),
  java.util.Map.entry("entity.experience_orb.pickup", "userpack_40"),
  java.util.Map.entry("entity.player.levelup", "userpack_41"),
  java.util.Map.entry("entity.player.burp", "userpack_42"),
  java.util.Map.entry("entity.generic.drink", "userpack_43"),
  java.util.Map.entry("entity.item.break", "userpack_44"),
  java.util.Map.entry("entity.generic.explode", "userpack_45"),
  java.util.Map.entry("entity.creeper.primed", "userpack_46"),
  java.util.Map.entry("entity.wither.death", "userpack_47"),
  java.util.Map.entry("entity.generic.splash", "userpack_48"),
  java.util.Map.entry("item.totem.use", "userpack_49"),
  java.util.Map.entry("block.chest.open", "userpack_50"),
  java.util.Map.entry("block.chest.close", "userpack_51"),
  java.util.Map.entry("block.wooden_door.open", "userpack_52"),
  java.util.Map.entry("block.wooden_door.close", "userpack_53"),
  java.util.Map.entry("block.anvil.land", "userpack_54"),
  java.util.Map.entry("block.anvil.use", "userpack_55"),
  java.util.Map.entry("block.anvil.destroy", "userpack_56"),
  java.util.Map.entry("block.fire.extinguish", "userpack_57"),
  java.util.Map.entry("item.flintandsteel.use", "userpack_58"),
  java.util.Map.entry("ui.button.click", "userpack_59"));
 public ArchiveSounds(){super("Minecraft Sounds","Звуки Minecraft из sounds.zip",Category.VISUALS,"volume-2");I=this;add(new DirectionalAudioSetting());}
 /** The vanilla option owns persistence and its sound-engine reload callback. */
 private static final class DirectionalAudioSetting extends BoolSetting {
  DirectionalAudioSetting(){super("3D-звук (наушники)",false);toggleAnim=on()?1f:0f;}
  @Override public Boolean get(){var mc=MinecraftClient.getInstance();return mc!=null && mc.options!=null && mc.options.getDirectionalAudio().getValue();}
  @Override public boolean on(){return get();}
  @Override public void set(Boolean value){var mc=MinecraftClient.getInstance();if(mc!=null && mc.options!=null){mc.options.getDirectionalAudio().setValue(Boolean.TRUE.equals(value));mc.options.write();}}
  @Override public void toggle(){set(!on());}
  @Override public void load(JsonElement ignored){} // Never overwrite Minecraft's own options.txt.
  @Override public void reset(){set(false);}
 }
 public static SoundInstance remap(SoundInstance original){
  if(I==null||!I.isEnabled()||!(original instanceof PositionedSoundInstance)||original.isRepeatable()||!original.canPlay()||!original.getId().getNamespace().equals("minecraft"))return original;
  String replacement=EVENTS.get(original.getId().getPath());if(replacement==null)return original;
  // getVolume()/getPitch() require a resolved Sound and crash before SoundSystem.play resolves it.
  // If another mod changes the instance, safely leave its original sound untouched.
  if (!(original instanceof AbstractSoundInstanceAccessor raw)) return original;
  return new PositionedSoundInstance(Identifier.of("montana",replacement),original.getCategory(),raw.montana$getBaseVolume(),raw.montana$getBasePitch(),SoundInstance.createRandom(),false,0,original.getAttenuationType(),original.getX(),original.getY(),original.getZ(),original.isRelative());
 }
}
