package dev.montana.mixin;
import dev.montana.modules.FreeLook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
@Mixin(Camera.class) public abstract class CameraMixin {
 @ModifyArgs(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/Camera;setRotation(FF)V"),require=0)
 private void montana$freeLook(Args args){if(FreeLook.cameraActive()){args.set(0,FreeLook.yaw());args.set(1,FreeLook.pitch());}}
 @ModifyArg(method="update",at=@At(value="INVOKE",target="Lnet/minecraft/client/render/Camera;clipToSpace(F)F"),index=0,require=0)
 private float montana$freeLookDistance(float distance){return FreeLook.cameraDistance(distance);}
}
