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

/** Binds that put a specific item into the hand (and optionally use it). */
public final class ItemBinds extends Module {
 private final KeySetting pearl=key("Эндер-жемчуг",KeySetting.NONE),gapple=key("Золотое яблоко",KeySetting.NONE),totem=key("Тотем во вторую руку",KeySetting.NONE),
  wind=key("Заряд ветра",KeySetting.NONE),rocket=key("Фейерверк",KeySetting.NONE),potion=key("Взрывное зелье",KeySetting.NONE);
 private final BoolSetting autoUse=bool("Сразу использовать (жемчуг, ветер, зелье, фейерверк)",true),back=bool("Возвращать прошлый слот",true);
 private int returnSlot=-1,returnIn;
 public ItemBinds(){super("Item Binds","Бинды на предметы: жемчуг, яблоко, тотем, заряд ветра и др.",Category.UTILITIES,"list");back.visibleIf(autoUse::on);}
 @Override public boolean onKey(int key,int action){return action==GLFW.GLFW_PRESS&&fire(key);}
 @Override public boolean onMouse(int button,int action){return action==GLFW.GLFW_PRESS&&fire(-100-button);}
 @Override public void onTick(){var p=MinecraftClient.getInstance().player;if(returnIn>0&&--returnIn==0&&p!=null&&returnSlot>=0){p.getInventory().selectedSlot=returnSlot;returnSlot=-1;}}
 private boolean fire(int code){
  if(code==KeySetting.NONE)return false;
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.interactionManager==null||mc.currentScreen!=null)return false;
  if(code==pearl.get())return select(Items.ENDER_PEARL,true);
  if(code==gapple.get())return select(Items.GOLDEN_APPLE,false);
  if(code==wind.get())return select(Items.WIND_CHARGE,true);
  if(code==rocket.get())return select(Items.FIREWORK_ROCKET,true);
  if(code==potion.get())return select(Items.SPLASH_POTION,true);
  if(code==totem.get()){offhand(Items.TOTEM_OF_UNDYING);return true;}
  return false;
 }
 private static int find(Item item){var inv=MinecraftClient.getInstance().player.getInventory();for(int i=0;i<36;i++)if(inv.getStack(i).isOf(item))return i;return -1;}
 private void offhand(Item item){
  var mc=MinecraftClient.getInstance();var p=mc.player;if(p.getOffHandStack().isOf(item))return;
  int i=find(item);if(i<0){p.sendMessage(Text.literal("Нет предмета: "+item.getName().getString()),true);return;}
  mc.interactionManager.clickSlot(p.playerScreenHandler.syncId,i<9?36+i:i,40,SlotActionType.SWAP,p);
 }
 private boolean select(Item item,boolean usable){
  var mc=MinecraftClient.getInstance();var p=mc.player;var inv=p.getInventory();int prev=inv.selectedSlot;
  if(item==Items.GOLDEN_APPLE&&find(item)<0)item=Items.ENCHANTED_GOLDEN_APPLE;
  int i=find(item);if(i<0){p.sendMessage(Text.literal("Нет предмета: "+item.getName().getString()),true);return true;}
  if(i<9)inv.selectedSlot=i;else mc.interactionManager.clickSlot(p.playerScreenHandler.syncId,i,prev,SlotActionType.SWAP,p);
  if(usable&&autoUse.on()&&!p.getItemCooldownManager().isCoolingDown(p.getMainHandStack())){
   mc.interactionManager.interactItem(p,Hand.MAIN_HAND);p.swingHand(Hand.MAIN_HAND);
   if(back.on()&&i<9&&i!=prev){returnSlot=prev;returnIn=2;}
  }
  return true;
 }
}
