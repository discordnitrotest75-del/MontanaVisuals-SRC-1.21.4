package dev.montana.mixin;
import dev.montana.fx.HitTintState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
@Mixin(LivingEntityRenderState.class)
public abstract class LivingStateMixin implements HitTintState {
 @Unique private int montana$tint=0;
 public int montana$getTint(){return montana$tint;}
 public void montana$setTint(int tint){montana$tint=tint;}
}
