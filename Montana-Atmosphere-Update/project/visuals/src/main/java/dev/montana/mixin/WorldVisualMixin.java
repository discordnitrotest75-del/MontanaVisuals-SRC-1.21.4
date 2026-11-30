package dev.montana.mixin;
import dev.montana.modules.Atmosphere;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(World.class)
public abstract class WorldVisualMixin {
 private boolean montana$client(){return (Object)this==MinecraftClient.getInstance().world;}
 @Inject(method="getRainGradient",at=@At("RETURN"),cancellable=true)
 private void montana$rain(float delta,CallbackInfoReturnable<Float> ci){var a=Atmosphere.I;if(montana$client()){float raw=ci.getReturnValueF();ci.setReturnValue(dev.montana.fx.VisualWeather.rain(raw,a==null?raw:a.rain(raw)));}}
 @Inject(method="getThunderGradient",at=@At("RETURN"),cancellable=true)
 private void montana$thunder(float delta,CallbackInfoReturnable<Float> ci){var a=Atmosphere.I;if(montana$client()){float raw=ci.getReturnValueF();ci.setReturnValue(dev.montana.fx.VisualWeather.thunder(raw,a==null?raw:a.thunder(raw)));}}
}
