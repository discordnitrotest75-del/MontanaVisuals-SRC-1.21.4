package dev.montana.mixin;
import dev.montana.modules.Atmosphere;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.util.math.Vec3d;
/** WorldAccess.getLunarTime() берёт время напрямую из свойств, поэтому переопределяем только клиентский вид неба. */
@Mixin(ClientWorld.class)
public abstract class ClientSkyTimeMixin {
 @Inject(method="getSkyColor",at=@At("RETURN"),cancellable=true)
 private void montana$sky(Vec3d pos,float delta,CallbackInfoReturnable<Integer> cir){var a=Atmosphere.I;if(a!=null)cir.setReturnValue(a.skyColor(cir.getReturnValue()));}
}
