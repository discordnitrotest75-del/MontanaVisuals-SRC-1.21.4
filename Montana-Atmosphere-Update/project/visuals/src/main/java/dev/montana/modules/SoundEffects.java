package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.mixin.AbstractSoundInstanceAccessor;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
/** Per-group volume for game sounds and a custom hit sound. */
public final class SoundEffects extends Module {
 public static SoundEffects I;
 private final NumberSetting hits=num("Удары и урон",0,2,.05,1).suffix("x"),bow=num("Лук и арбалет",0,2,.05,1).suffix("x"),pearl=num("Жемчуг и телепорт",0,2,.05,1).suffix("x"),
  explode=num("Взрывы",0,2,.05,1).suffix("x"),totem=num("Тотем",0,2,.05,1).suffix("x"),eat=num("Еда и зелья",0,2,.05,1).suffix("x"),steps=num("Шаги",0,2,.05,1).suffix("x"),
  xp=num("Опыт и уровни",0,2,.05,1).suffix("x"),blocks=num("Ломание и установка блоков",0,2,.05,1).suffix("x"),ui=num("Интерфейс",0,2,.05,1).suffix("x");
 private final ModeSetting hitSound=mode("Свой звук удара","Обычный","Обычный","Колокольчик","Щелчок","Опыт","Наковальня","Аметист","Бас");
 private final NumberSetting hitPitch=num("Тон звука удара",.5,2,.05,1);
 private static final Map<SoundInstance,Boolean> seen=Collections.synchronizedMap(new WeakHashMap<>());
 public SoundEffects(){super("Sound Effects","Громкость отдельных звуков и свой звук удара",Category.VISUALS,"volume-2");I=this;hitPitch.visibleIf(()->!hitSound.is("Обычный"));}
 private float mult(String p){
  if(p.startsWith("entity.player.attack")||p.endsWith(".hurt")||p.contains("shield.block"))return hits.f();
  if(p.startsWith("entity.arrow")||p.startsWith("item.crossbow")||p.contains("trident"))return bow.f();
  if(p.contains("ender_pearl")||p.contains("teleport"))return pearl.f();
  if(p.contains("explode")||p.contains("tnt")||p.contains("firework_rocket.blast")||p.contains("firework_rocket.large_blast"))return explode.f();
  if(p.startsWith("item.totem"))return totem.f();
  if(p.contains(".eat")||p.contains(".drink")||p.contains("burp")||p.contains("splash_potion"))return eat.f();
  if(p.endsWith(".step"))return steps.f();
  if(p.contains("experience")||p.contains("levelup"))return xp.f();
  if(p.startsWith("block.")&&(p.endsWith(".break")||p.endsWith(".place")||p.endsWith(".hit")))return blocks.f();
  if(p.startsWith("ui."))return ui.f();
  return 1f;
 }
 private String custom(){return switch(hitSound.get()){case "Колокольчик"->"block.note_block.bell";case "Щелчок"->"block.note_block.hat";case "Опыт"->"entity.experience_orb.pickup";
  case "Наковальня"->"block.anvil.land";case "Аметист"->"block.amethyst_block.chime";case "Бас"->"block.note_block.bass";default->null;};}
 public static SoundInstance apply(SoundInstance s){
  var m=I;if(m==null||s==null||!m.isEnabled())return s;
  try{
   Identifier id=s.getId();if(id==null)return s;String p=id.getPath();
   String c=m.custom();
   if(c!=null&&p.startsWith("entity.player.attack")&&!seen.containsKey(s)){
    SoundInstance r=new PositionedSoundInstance(SoundEvent.of(Identifier.ofVanilla(c)),s.getCategory(),.9f*m.hits.f(),m.hitPitch.f(),SoundInstance.createRandom(),s.getX(),s.getY(),s.getZ());
    seen.put(r,true);return r;
   }
   float k=m.mult(p);
   if(k!=1f&&s instanceof AbstractSoundInstance a&&seen.put(s,true)==null){var acc=(AbstractSoundInstanceAccessor)a;acc.montana$setBaseVolume(acc.montana$getBaseVolume()*k);}
  }catch(Throwable ignored){}
  return s;
 }
}
