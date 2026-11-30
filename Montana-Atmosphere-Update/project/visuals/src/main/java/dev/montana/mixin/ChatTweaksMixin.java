package dev.montana.mixin;
import dev.montana.modules.ChatTweaks;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.text.Text;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.client.gui.hud.MessageIndicator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import java.util.List;
@Mixin(ChatHud.class)
public abstract class ChatTweaksMixin {
 @Shadow @Final private List<ChatHudLine> messages;
 @Shadow @Final private List<ChatHudLine.Visible> visibleMessages;
 @ModifyVariable(method="addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",at=@At("HEAD"),argsOnly=true,ordinal=0,require=0)
 private Text montana$decorate(Text message,Text original,MessageSignatureData signature,MessageIndicator indicator){
  if(!ChatTweaks.on())return message;
  // Never merge signed messages: their signatures must remain independently addressable.
  if(signature!=null){ChatTweaks.I.resetRepeat();return ChatTweaks.I.decorate(message,false);}
  if(messages.isEmpty()||!ChatTweaks.I.isLast(messages.get(0).content()))ChatTweaks.I.resetRepeat();
  boolean repeat=ChatTweaks.I.isRepeat(message);
  if(repeat){
   messages.remove(0);
   // Wrapped visible lines are newest-first. The first line is the end of the entry.
   if(!visibleMessages.isEmpty()){
    visibleMessages.remove(0);
    while(!visibleMessages.isEmpty()&&!visibleMessages.get(0).endOfEntry())visibleMessages.remove(0);
   }
  }
  return ChatTweaks.I.decorate(message,repeat);
 }
 @ModifyConstant(method={"addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V","addVisibleMessage"},constant=@Constant(intValue=100),require=0)
 private int montana$history(int v){return ChatTweaks.on()?ChatTweaks.I.history.i():v;}
}
