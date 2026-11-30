package dev.montana.mixin;
import dev.montana.modules.InterfaceAnimations;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public abstract class TabAnimationMixin {
 @Unique private boolean montana$translated;
 @Inject(method="renderPlayerList",at=@At("HEAD"),cancellable=true) private void montana$begin(DrawContext ctx,RenderTickCounter ticks,CallbackInfo ci){
  montana$translated=false;if(dev.montana.modules.StreamerMode.hideTab()){ci.cancel();return;}
  float y=InterfaceAnimations.I==null?0:InterfaceAnimations.I.tabOffset();float scale=InterfaceAnimations.I==null?1:InterfaceAnimations.I.tabScale();montana$translated=y!=0||scale!=1;
  if(montana$translated){ctx.getMatrices().push();ctx.getMatrices().translate(0,y,0);float center=ctx.getScaledWindowWidth()/2f;ctx.getMatrices().translate(center,0,0);ctx.getMatrices().scale(scale,scale,1);ctx.getMatrices().translate(-center,0,0);}
 }
 @Inject(method="renderPlayerList",at=@At("RETURN")) private void montana$end(DrawContext ctx,RenderTickCounter ticks,CallbackInfo ci){if(montana$translated){ctx.getMatrices().pop();montana$translated=false;}}
}
