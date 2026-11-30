package dev.montana.mixin;
import dev.montana.fx.Ghost;
import dev.montana.fx.HitTintState;
import dev.montana.modules.VisualEffects;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.ColorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LivingEntityRenderer.class)
public abstract class LivingRenderMixin {
 @Unique private int montana$tint=0;
 @Redirect(method="render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/VertexConsumerProvider;getBuffer(Lnet/minecraft/client/render/RenderLayer;)Lnet/minecraft/client/render/VertexConsumer;"))
 private VertexConsumer montana$flatBody(VertexConsumerProvider provider,net.minecraft.client.render.RenderLayer layer){
  // Preserve the original texture/layer and its buffer lifetime. Flat overlays previously
  // requested another layer before the base model finished, invalidating its consumer.

  return provider.getBuffer(layer);
 }

 @Inject(method="updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",at=@At("TAIL"))
 private void montana$state(LivingEntity e,LivingEntityRenderState state,float delta,CallbackInfo ci){int tint=VisualEffects.hitTint(e);((HitTintState)state).montana$setTint(tint);if(tint!=0)state.hurt=false;}
 @Inject(method="render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At("HEAD"))
 private void montana$begin(LivingEntityRenderState state,MatrixStack matrices,VertexConsumerProvider consumers,int light,CallbackInfo ci){montana$tint=Ghost.rendering?0:((HitTintState)state).montana$getTint();}
 @ModifyArg(method="render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/entity/model/EntityModel;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"),index=4)
 private int montana$color(int original){return montana$tint==0||!VisualEffects.hitTintBody()?original:dev.montana.util.TintMath.blend(original,montana$tint);}
 @Redirect(method="render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/EntityRenderState;FF)V"))
 private void montana$features(FeatureRenderer feature,MatrixStack matrices,VertexConsumerProvider consumers,int light,EntityRenderState state,float yaw,float pitch){
  if(Ghost.rendering)return;
  if(dev.montana.modules.Emotes.hideHeldItems(state)&&feature instanceof net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer)return;
  int tint=montana$tint;
  if(tint!=0 && feature instanceof ArmorFeatureRenderer && VisualEffects.hitTintArmor()) {
   VertexConsumerProvider wrapped=layer -> {
    String name=layer.toString().toLowerCase(java.util.Locale.ROOT);
    if(name.contains("glint")||name.contains("trim"))return consumers.getBuffer(layer);
    return new MontanaTintConsumer(consumers.getBuffer(layer),tint);
   };
   feature.render(matrices,wrapped,light,state,yaw,pitch);
  } else feature.render(matrices,consumers,light,state,yaw,pitch);
 }
 @Unique private static final class MontanaTintConsumer implements VertexConsumer {
  private final VertexConsumer base;private final int tint;
  MontanaTintConsumer(VertexConsumer base,int tint){this.base=base;this.tint=tint;}
  public VertexConsumer vertex(float x,float y,float z){base.vertex(x,y,z);return this;}
  public VertexConsumer color(int r,int g,int b,int a){base.color(r*ColorHelper.getRed(tint)/255,g*ColorHelper.getGreen(tint)/255,b*ColorHelper.getBlue(tint)/255,a*ColorHelper.getAlpha(tint)/255);return this;}
  public VertexConsumer texture(float u,float v){base.texture(u,v);return this;}
  public VertexConsumer overlay(int u,int v){base.overlay(u,v);return this;}
  public VertexConsumer light(int u,int v){base.light(u,v);return this;}
  public VertexConsumer normal(float x,float y,float z){base.normal(x,y,z);return this;}
 }
}
