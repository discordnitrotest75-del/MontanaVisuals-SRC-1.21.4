package dev.montana.mixin;
import dev.montana.modules.Atmosphere;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(BackgroundRenderer.class)
public abstract class FogMixin {
 @Inject(method="getFogColor",at=@At("RETURN"),cancellable=true)
 private static void montana$fogColor(Camera camera,float tickDelta,net.minecraft.client.world.ClientWorld world,int viewDistance,float skyDarkness,CallbackInfoReturnable<Vector4f> ci){var a=Atmosphere.I;if(a!=null)ci.setReturnValue(a.fogColor(ci.getReturnValue(),camera));}
 @Inject(method="applyFog",at=@At("RETURN"),cancellable=true)
 private static void montana$fog(Camera camera,BackgroundRenderer.FogType type,Vector4f color,float viewDistance,boolean thickFog,float tickDelta,CallbackInfoReturnable<Fog> ci){if(thickFog)return;var fog=ci.getReturnValue();var a=Atmosphere.I;if(a!=null)fog=a.fog(fog,camera,type);var rain=dev.montana.modules.RealisticRain.I;if(rain!=null)fog=rain.rainFog(fog,camera,type);ci.setReturnValue(fog);}
}
