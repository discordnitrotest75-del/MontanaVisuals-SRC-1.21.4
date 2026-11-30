package dev.montana.mixin;
import dev.montana.modules.Atmosphere;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Клиентское время суток: сервер продолжает присылать своё время, мы меняем только то, что видит небо и освещение. */
@Mixin(ClientWorld.Properties.class)
public abstract class ClientTimeOfDayMixin {
 @Inject(method="getTimeOfDay",at=@At("HEAD"),cancellable=true)
 private void montana$time(CallbackInfoReturnable<Long> cir){var a=Atmosphere.I;if(a!=null&&a.visualTime())cir.setReturnValue(a.timeOfDay());}
}
