package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.montana.modules.NoAnimations;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
@Mixin(InGameHud.class)
public abstract class NoRenderHudMixin {
 @Inject(method="renderOverlay",at=@At("HEAD"),cancellable=true)
 private void montana$overlay(DrawContext c,Identifier id,float a,CallbackInfo ci){if(NoAnimations.pumpkin()&&id!=null&&(id.getPath().contains("pumpkinblur")||id.getPath().contains("powder_snow")))ci.cancel();}
 @Inject(method="renderVignetteOverlay",at=@At("HEAD"),cancellable=true)
 private void montana$vignette(DrawContext c,Entity e,CallbackInfo ci){if(NoAnimations.vignette())ci.cancel();}
}
