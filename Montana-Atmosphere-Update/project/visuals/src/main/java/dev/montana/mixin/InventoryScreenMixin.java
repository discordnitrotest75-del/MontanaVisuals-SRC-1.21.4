package dev.montana.mixin;
import dev.montana.modules.StyledInventory;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.function.Function;

@Mixin(InventoryScreen.class) public abstract class InventoryScreenMixin {
 @Redirect(method="drawBackground",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIFFIIII)V"))
 private void montana$inventory(DrawContext c,Function<Identifier,RenderLayer> layer,Identifier tex,int x,int y,float u,float v,int w,int h,int tw,int th){
  if(StyledInventory.I!=null&&StyledInventory.I.isEnabled()&&StyledInventory.I.inventory.on())StyledInventory.inventory(c,x,y,w,h);else c.drawTexture(layer,tex,x,y,u,v,w,h,tw,th);
 }
 @Redirect(method="drawForeground",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"))
 private int montana$text(DrawContext c,TextRenderer f,Text text,int x,int y,int color,boolean shadow){return c.drawText(f,text,x,y,StyledInventory.I!=null&&StyledInventory.I.isEnabled()&&StyledInventory.I.inventory.on()?0xffd8dcdf:color,shadow);}
}
