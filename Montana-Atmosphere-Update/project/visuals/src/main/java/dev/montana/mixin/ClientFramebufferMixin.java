package dev.montana.mixin;
import dev.montana.modules.HandFx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Render layers must stay on the isolated hand target while it is captured. */
@Mixin(MinecraftClient.class)
public abstract class ClientFramebufferMixin {
 @Inject(method="getFramebuffer",at=@At("HEAD"),cancellable=true)
 private void montana$handTarget(CallbackInfoReturnable<Framebuffer> ci){Framebuffer target=HandFx.captureTarget();if(target!=null)ci.setReturnValue(target);}
}
