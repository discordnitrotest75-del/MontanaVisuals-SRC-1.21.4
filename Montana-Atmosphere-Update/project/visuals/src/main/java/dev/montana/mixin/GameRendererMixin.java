package dev.montana.mixin;
import dev.montana.Montana;
import dev.montana.modules.RenderTweaks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.joml.Matrix4f;
import dev.montana.modules.AspectRatio;
@Mixin(GameRenderer.class) public abstract class GameRendererMixin {
 @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.MinecraftClient client;
 @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.client.render.BufferBuilderStorage buffers;
 @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final public net.minecraft.client.render.item.HeldItemRenderer firstPersonRenderer;
 // Iris suppresses the vanilla hand call; render an isolated vanilla mask for the post effect.
 @Inject(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"))
 private void montana$irisHandMask(net.minecraft.client.render.Camera camera,float delta,Matrix4f projection,CallbackInfo ci,@com.llamalad7.mixinextras.sugar.Local net.minecraft.client.util.math.MatrixStack matrices){
  if(dev.montana.modules.HandFx.capturing()&&dev.montana.util.Compat.shaderPackActive()&&client.player!=null){
   dev.montana.modules.HandFx.renderIrisMask(firstPersonRenderer,delta,matrices,buffers.getEntityVertexConsumers(),client.player,client.getEntityRenderDispatcher().getLight(client.player,delta));
  }
 }
 @Inject(method="getFov",at=@At("RETURN"),cancellable=true) private void montana$zoom(net.minecraft.client.render.Camera camera,float delta,boolean changing,CallbackInfoReturnable<Float> cir){cir.setReturnValue(dev.montana.modules.Zoom.apply(cir.getReturnValue()));}
 @Inject(method="getBasicProjectionMatrix",at=@At("RETURN")) private void montana$aspect(float fov,CallbackInfoReturnable<Matrix4f> ci){AspectRatio.apply(ci.getReturnValue());}
 @Inject(method="render",at=@At("HEAD")) private void montana$frame(CallbackInfo ci){Montana.frameStart();}
 @Inject(method="renderWorld",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/GameRenderer;renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V",shift=At.Shift.BEFORE)) private void montana$beforeHand(net.minecraft.client.render.RenderTickCounter tickCounter,CallbackInfo ci){Montana.renderCompat(MinecraftClient.getInstance().gameRenderer.getCamera());dev.montana.modules.ShaderPackModule.renderPost();dev.montana.modules.MotionBlur.render();}
 @Redirect(method="renderWorld",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/GameRenderer;renderHand(Lnet/minecraft/client/render/Camera;FLorg/joml/Matrix4f;)V"))
 private void montana$handFx(GameRenderer renderer,net.minecraft.client.render.Camera camera,float delta,Matrix4f projection){dev.montana.modules.HandFx.render((GameRendererInvoker)renderer,camera,delta,projection);}
 @Inject(method="renderWorld",at=@At("TAIL")) private void montana$world(CallbackInfo ci){Montana.renderCompat(MinecraftClient.getInstance().gameRenderer.getCamera());}
 @Inject(method="tiltViewWhenHurt",at=@At("HEAD"),cancellable=true) private void montana$hurt(CallbackInfo ci){if((dev.montana.modules.NoHurtCam.I!=null&&dev.montana.modules.NoHurtCam.I.isEnabled())||(RenderTweaks.I!=null&&RenderTweaks.on(RenderTweaks.I.hurt)))ci.cancel();}
 @Inject(method="showFloatingItem",at=@At("HEAD"),cancellable=true) private void montana$totem(CallbackInfo ci){if(RenderTweaks.I!=null&&RenderTweaks.on(RenderTweaks.I.totem))ci.cancel();}
}
