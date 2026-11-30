package dev.montana.mixin;
import dev.montana.core.ModuleManager;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientPlayNetworkHandler.class) public abstract class NetworkMixin {
 @Inject(method="onWorldTimeUpdate",at=@At("TAIL")) private void montana$tps(CallbackInfo ci){dev.montana.util.Tps.update();}
 @Redirect(method="onEntityStatus",at=@At(value="INVOKE",target="Lnet/minecraft/client/particle/ParticleManager;addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;I)V"))
 private void montana$totem(ParticleManager manager,Entity entity,ParticleEffect effect,int maxAge){var m=ModuleManager.get("Totem Particles");if(m!=null&&m.isEnabled())m.onTotemPop(entity);else manager.addEmitter(entity,effect,maxAge);}
}
