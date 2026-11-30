package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Colors;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Soft glow around players, drawn as depth-tested light in the world.
 * Blocks always hide it (nothing is visible through walls), other players need
 * direct line of sight, and nothing is sent to the server: cosmetic only, not an ESP.
 */
public final class PlayerGlow extends Module {
 private final BoolSetting self=bool("Своё свечение (от третьего лица)",true), others=bool("Другие игроки",false);
 private final ColorSetting color=color("Цвет свечения",ColorSetting.Mode.CUSTOM,0xffff87c5);
 private final NumberSetting size=num("Размер",.5,2,.05,1), brightness=num("Яркость",.05,1,.05,.4), range=num("Радиус",4,48,1,24);
 private final BoolSetting pulse=bool("Пульсация",true);
 public PlayerGlow(){super("Player Glow","Мягкое свечение вокруг видимых игроков, стены его скрывают",Category.VISUALS,"users");range.visibleIf(others::on);}
 @Override public void onRender3D(float td){
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null)return;
  float t=dev.montana.Montana.time();int drawn=0;int previous=W3D.blend;W3D.blend=W3D.ADD;try{
  for(PlayerEntity p:mc.world.getPlayers()){
   if(drawn>=24)break;
   boolean me=p==mc.player;
   if(me){if(!self.on()||mc.options.getPerspective()==Perspective.FIRST_PERSON)continue;}
   else if(!others.on()||p.squaredDistanceTo(mc.player)>range.d()*range.d()||!mc.player.canSee(p))continue;
   if(!p.isAlive()||p.isSpectator()||p.isInvisibleTo(mc.player))continue;
   var pos=p.getLerpedPos(td);float h=p.getHeight();
   if(W3D.dist2(pos.x,pos.y+h*.5,pos.z)<1.2)continue;
   float k=brightness.f()*(pulse.on()?.82f+.18f*(float)Math.sin(t*2.2+p.getId()):1f);
   float s=p.getWidth()*.95f*size.f();int c=Colors.withAlphaF(color.get(),k);
   // Billboards sit in the body centre plane: the model itself hides the middle, so light shows around the silhouette.
   for(int i=0;i<4;i++)W3D.sprite(pos.x,pos.y+h*(.16+.23*i),pos.z,s*(i==3?.8f:1f),c);
   drawn++;
  }}finally{W3D.blend=previous;}
 }
}
