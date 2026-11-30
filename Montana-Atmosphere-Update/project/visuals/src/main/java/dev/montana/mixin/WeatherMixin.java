package dev.montana.mixin;
import dev.montana.modules.RealisticRain;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(WeatherRendering.class)
public abstract class WeatherMixin {
 @Inject(method="renderPrecipitation",at=@At("HEAD"),cancellable=true)
 private void montana$rain(World world,VertexConsumerProvider consumers,int ticks,float delta,Vec3d camera,CallbackInfo ci){if(dev.montana.fx.VisualWeather.snow()>.001f||RealisticRain.I!=null&&RealisticRain.I.hideVanilla())ci.cancel();}
 @Redirect(method="addParticlesAndSound",at=@At(value="INVOKE",target="Lnet/minecraft/client/world/ClientWorld;addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)V"))
 private void montana$vanillaSplash(ClientWorld world,ParticleEffect particle,double x,double y,double z,double vx,double vy,double vz){if(dev.montana.fx.VisualWeather.snow()<=.001f&&(RealisticRain.I==null||(!RealisticRain.I.hideVanilla()&&!(RealisticRain.I.hideSquareSplashes()&&particle==net.minecraft.particle.ParticleTypes.RAIN))))world.addParticle(particle,x,y,z,vx,vy,vz);}
}
