package dev.montana.mixin;
import dev.montana.Montana;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.network.ClientPlayerEntity;
import dev.montana.modules.FreeLook;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mouse.class) public abstract class MouseMixin {
 @Redirect(method="updateMouse",at=@At(value="INVOKE",target="Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"),require=0)
 private void montana$look(ClientPlayerEntity player,double dx,double dy){if(FreeLook.active())FreeLook.rotate(dx,dy);else player.changeLookDirection(dx,dy);}
 @Inject(method="onMouseButton",at=@At("HEAD"),cancellable=true) private void montana$button(long window,int button,int action,int mods,CallbackInfo ci){dev.montana.hud.HudStats.click(button,action);if(Montana.onMouse(button,action))ci.cancel();}
 @Inject(method="onMouseScroll",at=@At("HEAD"),cancellable=true) private void montana$scroll(long window,double x,double y,CallbackInfo ci){if(Montana.onScroll(y))ci.cancel();}
}
