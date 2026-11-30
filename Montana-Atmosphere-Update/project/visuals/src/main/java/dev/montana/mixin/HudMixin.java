package dev.montana.mixin;
import dev.montana.core.ModuleManager;
import dev.montana.modules.RenderTweaks;
import dev.montana.modules.StyledInventory;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import java.util.function.Function;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class) public abstract class HudMixin {
 @Redirect(method="renderHotbar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V"))
 private void montana$hotbar(DrawContext c,Function<Identifier,RenderLayer> layer,Identifier texture,int x,int y,int w,int h){
  String id=texture.getPath();boolean hot=id.equals("hud/hotbar")||id.equals("hud/hotbar_selection")||id.equals("hud/hotbar_offhand_left")||id.equals("hud/hotbar_offhand_right");
  if(hot&&StyledInventory.I!=null&&StyledInventory.I.isEnabled()&&StyledInventory.I.hotbar.on())StyledInventory.hotbar(c,id,x,y,w,h);else c.drawGuiTexture(layer,texture,x,y,w,h);
 }
 @Inject(method="renderCrosshair",at=@At("HEAD"),cancellable=true) private void montana$crosshair(CallbackInfo ci){var m=ModuleManager.get("Crosshair");if(m!=null&&m.isEnabled())ci.cancel();}
}
