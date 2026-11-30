package dev.montana.mixin;
import dev.montana.modules.InterfaceAnimations;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ChatHud.class)
public abstract class ChatAnimationMixin {
 @Unique private boolean montana$translated;
 @Inject(method="render",at=@At("HEAD"),cancellable=true) private void montana$begin(DrawContext ctx,int tick,int mouseX,int mouseY,boolean focused,CallbackInfo ci){
  montana$translated=false;if(dev.montana.modules.StreamerMode.hideChat()){ci.cancel();return;}
  float y=InterfaceAnimations.I==null?0:InterfaceAnimations.I.chatOffset();montana$translated=y!=0;
  if(montana$translated){ctx.getMatrices().push();ctx.getMatrices().translate(0,y,0);}
 }
 @Inject(method="render",at=@At("RETURN")) private void montana$end(DrawContext ctx,int tick,int mouseX,int mouseY,boolean focused,CallbackInfo ci){if(montana$translated){ctx.getMatrices().pop();montana$translated=false;}}
}
