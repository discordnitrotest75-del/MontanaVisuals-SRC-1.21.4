package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/** Hold RMB with an XP bottle: throws bottles faster. Every throw is still a normal item use checked by the server. */
public final class FastExp extends Module {
 private final NumberSetting perTick=num("Бутылок за тик",1,3,1,1);
 private final BoolSetting lookDown=bool("Только при взгляде вниз",false);
 public FastExp(){super("Fast EXP","Быстро бросает пузырьки опыта, пока зажата ПКМ",Category.UTILITIES,"sparkles");}
 @Override public void onTick(){
  var mc=MinecraftClient.getInstance();var p=mc.player;
  if(p==null||mc.interactionManager==null||mc.currentScreen!=null||!mc.options.useKey.isPressed())return;
  if(lookDown.on()&&p.getPitch()<55)return;
  Hand h=p.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)?Hand.MAIN_HAND:p.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE)?Hand.OFF_HAND:null;
  if(h==null)return;
  for(int k=0;k<perTick.i();k++){if(!p.getStackInHand(h).isOf(Items.EXPERIENCE_BOTTLE))break;mc.interactionManager.interactItem(p,h);p.swingHand(h);}
 }
}
