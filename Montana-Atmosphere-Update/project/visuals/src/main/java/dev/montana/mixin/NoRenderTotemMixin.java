package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.montana.modules.NoAnimations;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
@Mixin(GameRenderer.class)
public abstract class NoRenderTotemMixin {
 @Inject(method="showFloatingItem",at=@At("HEAD"),cancellable=true)
 private void montana$totem(ItemStack s,CallbackInfo ci){if(NoAnimations.totem()&&s!=null&&s.isOf(Items.TOTEM_OF_UNDYING))ci.cancel();}
}
