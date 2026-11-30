package dev.montana.mixin;
import dev.montana.core.ModuleManager;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(WorldRenderer.class) public abstract class WorldRendererMixin {
 @Inject(method="drawBlockOutline",at=@At("HEAD"),cancellable=true)
 private void montana$outline(CallbackInfo ci){var module=ModuleManager.get("Block Overlay");if(module!=null&&module.isEnabled())ci.cancel();}
}
