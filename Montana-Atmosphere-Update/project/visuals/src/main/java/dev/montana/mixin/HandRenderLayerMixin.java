package dev.montana.mixin;
import dev.montana.modules.HandFx;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Keep hand layer draws on their isolated target, after the layer sets its target. */
@Mixin(RenderLayer.class)
public abstract class HandRenderLayerMixin {
 @Inject(method="draw",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/BufferRenderer;drawWithGlobalProgram(Lnet/minecraft/client/render/BuiltBuffer;)V",shift=At.Shift.BEFORE))
 private void montana$handLayer(BuiltBuffer data,CallbackInfo ci){var target=HandFx.captureTarget();if(target!=null){target.beginWrite(false);RenderSystem.colorMask(true,true,true,true);}}
}
