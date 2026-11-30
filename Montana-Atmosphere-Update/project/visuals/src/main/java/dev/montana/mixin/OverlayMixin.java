package dev.montana.mixin;
import dev.montana.modules.RenderTweaks;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameOverlayRenderer.class) public abstract class OverlayMixin {
 @Inject(method="renderFireOverlay",at=@At("HEAD"),cancellable=true) private static void montana$fire(CallbackInfo ci){if(RenderTweaks.I!=null&&RenderTweaks.on(RenderTweaks.I.fire))ci.cancel();}
 @ModifyArg(method="renderFireOverlay",at=@At(value="INVOKE",target="Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"),index=1)
 private static float montana$lowerFire(float y){var m=RenderTweaks.I;return m!=null&&m.isEnabled()&&m.lowFire.on()?y-m.fireOffset.f():y;}
}
