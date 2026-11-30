package dev.montana.mixin;
import dev.montana.modules.Emotes;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerEntityModel.class)
public abstract class EmoteModelMixin {

 @Inject(method="setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V",at=@At("TAIL"))
 private void montana$emote(PlayerEntityRenderState state,CallbackInfo ci){Emotes.apply((PlayerEntityModel)(Object)this,state);}
}
