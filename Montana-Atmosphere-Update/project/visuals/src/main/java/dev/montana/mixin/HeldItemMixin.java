package dev.montana.mixin;
import dev.montana.modules.CustomHand;
import dev.montana.modules.SwingAnimation;
import dev.montana.modules.KnifeSkinsModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(HeldItemRenderer.class) public abstract class HeldItemMixin {
 @Shadow private void renderArmHoldingItem(MatrixStack matrices,VertexConsumerProvider vertices,int light,float equip,float swing,Arm arm){throw new AssertionError("Mixin shadow");}
 @ModifyVariable(method="renderFirstPersonItem",at=@At("HEAD"),argsOnly=true)
 private int montana$handLight(int light){return CustomHand.light(light);}
 @ModifyVariable(method="renderFirstPersonItem",at=@At("HEAD"),argsOnly=true,ordinal=2)
 private float montana$swingProgress(float progress){return SwingAnimation.progress(progress);}
 @Inject(method="renderFirstPersonItem",at=@At("HEAD"),cancellable=true)
 private void montana$knife(AbstractClientPlayerEntity p,float td,float pitch,Hand hand,float swing,ItemStack item,float equip,MatrixStack matrices,VertexConsumerProvider vertices,int light,CallbackInfo ci){
  if(CustomHand.hideHands()){ci.cancel();return;}
  if(KnifeSkinsModule.render(hand,item,swing,equip,matrices,vertices,light)){
   if(KnifeSkinsModule.handsEnabled()&&!p.isInvisible()&&!p.isSpectator()){
    matrices.push();try{
     KnifeSkinsModule.applyHandPose(matrices,hand,equip);
     // The native arm renderer invokes the active player renderer, including compatible 3D skin layers.
     // Swing/equip are already present in the shared knife pose; do not apply them twice.
     renderArmHoldingItem(matrices,vertices,light,0,0,p.getMainArm());
    }finally{matrices.pop();}
   }
   ci.cancel();
  }
 }
 @Inject(method="renderFirstPersonItem",at=@At(value="INVOKE",target="Lnet/minecraft/client/util/math/MatrixStack;push()V",shift=At.Shift.AFTER,ordinal=0))
 private void montana$hand(AbstractClientPlayerEntity p,float td,float pitch,Hand hand,float swing,ItemStack item,float equip,MatrixStack matrices,VertexConsumerProvider vertices,int light,CallbackInfo ci){CustomHand.apply(matrices,hand,item.isEmpty());SwingAnimation.apply(matrices,hand,swing);}
}
