package dev.montana.mixin;
import dev.montana.modules.BetterTab;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerListHud.class)
public abstract class BetterTabMixin {
 @Inject(method="renderLatencyIcon",at=@At("HEAD"),cancellable=true,require=0)
 private void montana$numericPing(DrawContext ctx,int width,int x,int y,PlayerListEntry entry,CallbackInfo ci){
  if(!BetterTab.on()||!BetterTab.I.numericPing.on())return;
  var tr=MinecraftClient.getInstance().textRenderer;int ms=entry.getLatency();String s=BetterTab.pingText(ms);
  ctx.drawTextWithShadow(tr,s,x+width-tr.getWidth(s)-1,y,BetterTab.pingColor(ms));ci.cancel();
 }
 @ModifyConstant(method="render",constant=@Constant(intValue=13),require=0)
 private int montana$pingColumn(int v){return v+BetterTab.extraWidth();}
 @ModifyConstant(method="collectPlayerEntries",constant=@Constant(longValue=80L),require=0)
 private long montana$maxPlayers(long v){return BetterTab.on()?BetterTab.I.maxPlayers.i():v;}
 @Inject(method="getPlayerName",at=@At("RETURN"),cancellable=true,require=0)
 private void montana$self(PlayerListEntry entry,CallbackInfoReturnable<Text> cir){
  var p=MinecraftClient.getInstance().player;
  if(p==null||!entry.getProfile().getId().equals(p.getUuid()))return;
  Text name=cir.getReturnValue();
  if(BetterTab.on()&&BetterTab.I.highlightSelf.on()){int c=BetterTab.I.selfColor.get()&0xffffff;name=name.copy().styled(style->style.withColor(c).withBold(true));}
  var cosmetics=dev.montana.core.ModuleManager.get(dev.montana.modules.Cosmetics.class);
  if(cosmetics!=null&&cosmetics.badge())name=Text.empty().append(Text.literal("ᴍ ").styled(style->style.withColor(0x8fcfff))).append(name);
  cir.setReturnValue(name);

 }
}
