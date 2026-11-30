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
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
/** One key swaps chestplate and elytra. */
public final class ElytraSwap extends Module {
 private final KeySetting bind=key("Клавиша",KeySetting.NONE);
 private final BoolSetting notify=bool("Подсказка над хотбаром",true);
 public ElytraSwap(){super("Elytra Swap","Меняет нагрудник и элитры одной клавишей",Category.UTILITIES,"wind");}
 @Override public boolean onKey(int key,int action){return action==GLFW.GLFW_PRESS&&key==bind.get()&&swap();}
 @Override public boolean onMouse(int button,int action){return action==GLFW.GLFW_PRESS&&-100-button==bind.get()&&swap();}
 private static boolean chestplate(ItemStack s){var eq=s.get(DataComponentTypes.EQUIPPABLE);return eq!=null&&eq.slot()==EquipmentSlot.CHEST&&!s.isOf(Items.ELYTRA);}
 private boolean swap(){
  var mc=MinecraftClient.getInstance();var p=mc.player;
  if(p==null||mc.interactionManager==null||mc.currentScreen!=null)return false;
  boolean wantElytra=!p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
  var inv=p.getInventory();int best=-1;
  for(int i=0;i<36&&best<0;i++){ItemStack s=inv.getStack(i);if(wantElytra?s.isOf(Items.ELYTRA):chestplate(s))best=i;}
  if(best<0){if(notify.on())p.sendMessage(Text.literal(wantElytra?"Элитры не найдены":"Нагрудник не найден"),true);return true;}
  int sync=p.playerScreenHandler.syncId;var im=mc.interactionManager;
  if(best<9)im.clickSlot(sync,6,best,SlotActionType.SWAP,p);
  else{im.clickSlot(sync,best,0,SlotActionType.PICKUP,p);im.clickSlot(sync,6,0,SlotActionType.PICKUP,p);im.clickSlot(sync,best,0,SlotActionType.PICKUP,p);}
  if(notify.on())p.sendMessage(Text.literal(wantElytra?"Надеты элитры":"Надет нагрудник"),true);
  return true;
 }
}
