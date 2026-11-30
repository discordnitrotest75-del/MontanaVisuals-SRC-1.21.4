package dev.montana.mixin;
import dev.montana.Montana;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Keyboard.class) public abstract class KeyboardMixin {
 @Inject(method="onKey",at=@At("HEAD"),cancellable=true) private void montana$key(long window,int key,int scancode,int action,int modifiers,CallbackInfo ci){if(Montana.onKey(key,action))ci.cancel();}
}
