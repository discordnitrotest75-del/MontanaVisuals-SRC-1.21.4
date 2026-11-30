package dev.montana.mixin;
import dev.montana.modules.BossBarTweaks;
import dev.montana.modules.RenderTweaks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BossBarHud.class) public abstract class BossBarMixin {
 @Unique private boolean montana$pushed;
 @Inject(method="render",at=@At("HEAD"),cancellable=true) private void montana$boss(DrawContext ctx,CallbackInfo ci){
  if((RenderTweaks.I!=null&&RenderTweaks.on(RenderTweaks.I.bossbar))||(BossBarTweaks.on()&&BossBarTweaks.I.hide.on())){ci.cancel();return;}
  montana$pushed=false;
  if(BossBarTweaks.on()){float s=BossBarTweaks.I.scale.f(),dy=BossBarTweaks.I.offsetY.f();float cx=ctx.getScaledWindowWidth()/2f;
   var m=ctx.getMatrices();m.push();m.translate(cx,dy,0);m.scale(s,s,1);m.translate(-cx,0,0);montana$pushed=true;}
 }
 @Inject(method="render",at=@At("RETURN")) private void montana$bossEnd(DrawContext ctx,CallbackInfo ci){if(montana$pushed){ctx.getMatrices().pop();montana$pushed=false;}}
}
