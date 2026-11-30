package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.montana.modules.NoAnimations;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityCullMixin {
 @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true)
 private <E extends Entity> void montana$cull(E e,Frustum f,double x,double y,double z,CallbackInfoReturnable<Boolean> cir){if(NoAnimations.hide(e,x,y,z))cir.setReturnValue(false);}
}
