package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.montana.modules.NoAnimations;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
@Mixin(InGameOverlayRenderer.class)
public abstract class NoRenderOverlayMixin {
 @Inject(method="renderFireOverlay",at=@At("HEAD"),cancellable=true)
 private static void montana$fire(MatrixStack m,VertexConsumerProvider v,CallbackInfo ci){if(NoAnimations.fire())ci.cancel();}
}
