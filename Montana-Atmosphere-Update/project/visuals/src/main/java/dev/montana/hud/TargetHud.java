package dev.montana.hud;
import dev.montana.core.*;
import dev.montana.gui.ClickGui;
import dev.montana.render.*;
import dev.montana.util.Tracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.util.Identifier;
import java.util.Locale;
/** Local client-side target information; never modifies entities or targeting. */
public final class TargetHud extends HudModule {
 private final ModeSetting trigger=mode("Показывать", "Наведение", "Наведение", "Наведение и удар", "После удара");
 private final NumberSetting duration=num("Время после удара",.5,10,.5,3).suffix("с");
 private final ModeSetting animation=mode("Анимация HUD","Масштаб","Масштаб","Подъём","Без анимации");
 private final NumberSetting animationSpeed=num("Скорость анимации HUD",4,24,1,12);
 private LivingEntity shown;private float visibility,healthBar;
 public TargetHud(){super("Target HUD","Имя, здоровье и портрет цели при наведении","target",.38f,.69f);w=214;h=62;duration.visibleIf(()->!trigger.is("Наведение"));animationSpeed.visibleIf(()->!animation.is("Без анимации"));}
 @Override public void onDisable(){shown=null;visibility=0;healthBar=0;}
 @Override protected void draw(){
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null)return;
  boolean editing=mc.currentScreen instanceof ClickGui g&&g.hudEditor(); LivingEntity target=null;
  if(!trigger.is("После удара")&&mc.targetedEntity instanceof LivingEntity e&&e.isAlive()&&!e.isInvisibleTo(mc.player)&&mc.player.canSee(e))target=e;
  if(target==null&&!trigger.is("Наведение")&&System.currentTimeMillis()-Tracker.lastAttack<duration.d()*1000&&Tracker.target instanceof LivingEntity e&&e.isAlive()&&!e.isRemoved()&&!e.isInvisibleTo(mc.player)&&mc.player.canSee(e))target=e;
  if(target==null&&editing)target=mc.player;
  if(shown!=null&&(shown.isRemoved()||!shown.isAlive()||shown.isInvisibleTo(mc.player)||(!editing&&!mc.player.canSee(shown)))){shown=null;visibility=0;}
  if(target!=null&&target!=shown){shown=target;visibility=animation.is("Без анимации")?1:.15f;healthBar=Math.max(0,Math.min(1,target.getHealth()/Math.max(.01f,target.getMaxHealth())));}
  if(shown==null)return;
  visibility=animation.is("Без анимации")?(target!=null?1:0):Anim.to(visibility,target!=null?1:0,animationSpeed.f());
  if(visibility<.005f){shown=null;return;}target=shown;
  w=214;h=62;R2D.push();
  if(animation.is("Масштаб")){float sc=Math.max(.001f,visibility);R2D.translate(w*.5f,h*.5f);R2D.scale(sc);R2D.translate(-w*.5f,-h*.5f);}
  else if(animation.is("Подъём"))R2D.translate(0,(1-visibility)*18);
  HudStyle.panel(0,0,w,h,10);R2D.rect(8,8,46,46,4,0x14ffffff);
  portrait(target);String name=target.getDisplayName().getString();float health=Math.max(0,target.getHealth()),max=Math.max(.01f,target.getMaxHealth());
  Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(name,13,145),62,19,13,0xfff4f5f7);
  Font.MEDIUM.drawMid(String.format(Locale.ROOT,"%.1f / %.1f HP",health,max),62,36,11.5f,0xffdcdee2);
  healthBar=Anim.to(healthBar,Math.min(1,health/max),9);
  R2D.rect(62,48,140,5,2.5f,0x26ffffff);R2D.shadow(62,48,140*healthBar,5,2.5f,6,0x30ffffff);R2D.rect(62,48,140*healthBar,5,2.5f,0xffffffff);R2D.pop();
 }
 private void portrait(LivingEntity e){
  Identifier id=null;int u=8,v=8,sw=8,tw=64,th=64;
  if(e instanceof AbstractClientPlayerEntity player)id=player.getSkinTextures().texture();
  else if(e.getType()==EntityType.COW){id=Identifier.ofVanilla("textures/entity/cow/cow.png");u=6;v=6;th=32;}
  else if(e.getType()==EntityType.PIG){id=Identifier.ofVanilla("textures/entity/pig/pig.png");th=32;}
  else if(e.getType()==EntityType.SHEEP){id=Identifier.ofVanilla("textures/entity/sheep/sheep.png");u=6;v=6;sw=6;th=32;}
  else if(e.getType()==EntityType.ZOMBIE)id=Identifier.ofVanilla("textures/entity/zombie/zombie.png");
  else if(e.getType()==EntityType.CREEPER){id=Identifier.ofVanilla("textures/entity/creeper/creeper.png");th=32;}
  if(id!=null){R2D.flushVanilla();R2D.ctx.drawTexture(RenderLayer::getGuiTextured,id,11,11,(float)u,(float)v,40,40,sw,sw,tw,th);if(e instanceof AbstractClientPlayerEntity)R2D.ctx.drawTexture(RenderLayer::getGuiTextured,id,11,11,40f,8f,40,40,8,8,64,64);R2D.flushVanilla();}
  else {var egg=SpawnEggItem.forEntity(e.getType());if(egg!=null)R2D.itemNoOverlay(new ItemStack(egg),14,14,34);else Icons.draw("paw-print",31,31,24,0xffc7d1e0);}
 }
}
