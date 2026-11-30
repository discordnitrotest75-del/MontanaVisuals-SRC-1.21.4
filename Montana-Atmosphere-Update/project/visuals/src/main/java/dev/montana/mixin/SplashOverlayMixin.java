package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.gui.screen.SplashOverlay;
import java.util.function.IntSupplier;
/** Plain dark loading background instead of the Mojang red. */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
 @Shadow @Final @Mutable private static IntSupplier BRAND_ARGB;
 @Inject(method="<clinit>",at=@At("TAIL"))
 private static void montana$brand(CallbackInfo ci){BRAND_ARGB=()->0xFF0B0C12;}
}
