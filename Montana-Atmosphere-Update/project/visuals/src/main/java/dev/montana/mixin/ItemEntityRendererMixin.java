package dev.montana.mixin;
import dev.montana.util.ItemStateAccess;
import dev.montana.modules.ItemPhysics;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemEntityRenderer.class) public abstract class ItemEntityRendererMixin {
 @Inject(method="updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",at=@At("TAIL"))
 private void montana$state(ItemEntity item,ItemEntityRenderState state,float delta,CallbackInfo ci){((ItemStateAccess)state).montana$setOnGround(item.isOnGround());}
 @Redirect(method="render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/util/math/MathHelper;sin(F)F"))
 private float montana$bob(float value){return ItemPhysics.I!=null&&ItemPhysics.I.isEnabled()?-1f:MathHelper.sin(value);}
 @Inject(method="render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/entity/ItemEntityRenderer;renderStack(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/ItemStackEntityRenderState;Lnet/minecraft/util/math/random/Random;)V"))
 private void montana$rotate(ItemEntityRenderState state,MatrixStack matrices,VertexConsumerProvider vertices,int light,CallbackInfo ci){var m=ItemPhysics.I;if(m==null||!m.isEnabled())return;boolean ground=((ItemStateAccess)state).montana$isOnGround();float angle=ground?90f:(m.spin.on()?state.age*8*m.speed.f():0);matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(angle));}
}
