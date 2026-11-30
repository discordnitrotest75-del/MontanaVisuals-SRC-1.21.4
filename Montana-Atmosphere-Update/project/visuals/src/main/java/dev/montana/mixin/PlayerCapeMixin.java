package dev.montana.mixin;

import dev.montana.core.ModuleManager;
import dev.montana.modules.Cosmetics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Change only the local player's cape texture, keeping vanilla geometry and animation. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class PlayerCapeMixin {
 @Inject(method="getSkinTextures",at=@At("RETURN"),cancellable=true)
 private void montana$cape(CallbackInfoReturnable<SkinTextures> cir){
  var mc=MinecraftClient.getInstance();
  if((Object)this!=mc.player)return;
  Cosmetics c=ModuleManager.get(Cosmetics.class);if(c==null||!c.isEnabled())return;
  SkinTextures s=cir.getReturnValue();if(s==null)return;
  cir.setReturnValue(new SkinTextures(s.texture(),s.textureUrl(),c.capeTexture()==null?s.capeTexture():c.capeTexture(),s.elytraTexture(),s.model(),s.secure()));
 }
}
