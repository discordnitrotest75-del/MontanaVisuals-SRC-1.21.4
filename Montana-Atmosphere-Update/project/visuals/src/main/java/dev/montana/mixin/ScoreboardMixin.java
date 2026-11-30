package dev.montana.mixin;
import dev.montana.modules.ScoreboardTweaks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.number.BlankNumberFormat;
import net.minecraft.scoreboard.number.NumberFormat;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public abstract class ScoreboardMixin {
 private static final String SIDEBAR="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V";
 private static final String SIDEBAR_OUTER="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V";
 private static boolean montana$logged;
 private static boolean montana$hidden(){
  var r=dev.montana.modules.RenderTweaks.I;
  if(dev.montana.modules.StreamerMode.hideScoreboard() || (r!=null&&dev.montana.modules.RenderTweaks.on(r.scoreboard)))return true;
  if(!ScoreboardTweaks.on())return false;
  var t=ScoreboardTweaks.I;
  return t.hide.on()||(t.autoHide.on()&&!MinecraftClient.getInstance().options.playerListKey.isPressed());
 }
 /** Second, independent hook on the per-frame sidebar layer (team-coloured sidebars on servers go through here too). */
 @Inject(method=SIDEBAR_OUTER,at=@At("HEAD"),cancellable=true,require=0)
 private void montana$hideOuter(DrawContext ctx,RenderTickCounter counter,CallbackInfo ci){if(montana$hidden())ci.cancel();}
 @WrapMethod(method=SIDEBAR)
 private void montana$renderSidebar(DrawContext ctx,ScoreboardObjective objective,Operation<Void> original){
  if(!montana$logged){montana$logged=true;dev.montana.Montana.LOG.info("[Montana] Scoreboard hook active");}
  if(montana$hidden())return;
  if(!ScoreboardTweaks.on()){original.call(ctx,objective);return;}
  var t=ScoreboardTweaks.I;
  float s=t.scale.f(),w=ctx.getScaledWindowWidth(),h=ctx.getScaledWindowHeight()/2f;var m=ctx.getMatrices();
  m.push();
  try{m.translate(w-t.offsetX.f(),h+t.offsetY.f(),0);m.scale(s,s,1);m.translate(-w,-h,0);original.call(ctx,objective);}
  finally{m.pop();}
 }
 @Redirect(method=SIDEBAR,at=@At(value="INVOKE",target="Lnet/minecraft/scoreboard/ScoreboardObjective;getNumberFormatOr(Lnet/minecraft/scoreboard/number/NumberFormat;)Lnet/minecraft/scoreboard/number/NumberFormat;"),require=0)
 private NumberFormat montana$numbers(ScoreboardObjective objective,NumberFormat fallback){
  if(ScoreboardTweaks.on()&&ScoreboardTweaks.I.hideNumbers.on())return BlankNumberFormat.INSTANCE;return objective.getNumberFormatOr(fallback);
 }
 @Redirect(method=SIDEBAR,at=@At(value="INVOKE",target="Lnet/minecraft/client/option/GameOptions;getTextBackgroundColor(F)I"),require=0)
 private int montana$background(GameOptions options,float opacity){int c=options.getTextBackgroundColor(opacity);return ScoreboardTweaks.on()?ScoreboardTweaks.backgroundColor(c):c;}
}
