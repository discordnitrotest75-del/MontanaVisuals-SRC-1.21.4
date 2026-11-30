package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.RenderTickCounter;
@Mixin(RenderTickCounter.Dynamic.class)
public abstract class TickSyncMixin {
 @Shadow private float tickDelta;
 @Shadow @Final private float tickTime;
 @Inject(method="beginRenderTick(J)I",at=@At("HEAD"))
 private void montana$sync(long t,CallbackInfoReturnable<Integer> cir){tickDelta=dev.montana.modules.TickSync.adjust(t,tickDelta,tickTime);}
}
