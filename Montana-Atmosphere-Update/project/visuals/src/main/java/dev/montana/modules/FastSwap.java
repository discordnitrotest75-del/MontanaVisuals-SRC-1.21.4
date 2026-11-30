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

/** Swaps two items by a bind without opening the inventory (vanilla swap packet). */
public final class FastSwap extends Module {
 private final KeySetting bind=key("Клавиша свапа",KeySetting.NONE);
 private final ModeSetting mode=mode("Режим","Текущий слот ↔ вторая рука","Текущий слот ↔ вторая рука","Слот A ↔ вторая рука","Слот A ↔ слот B");
 private final NumberSetting a=num("Слот A",1,9,1,1),b=num("Слот B",1,9,1,2);
 public FastSwap(){super("Fast Swap","Один клик — один свап. Выбери режим, укажи слоты панели 1–9 и назначь клавишу",Category.UTILITIES,"route");a.visibleIf(()->mode.index()>0);b.visibleIf(()->mode.index()==2);button("Пресет: предмет в руке ↔ оффхэнд",()->mode.setIndex(0));button("Пресет: слот 1 ↔ слот 2",()->{mode.setIndex(2);a.set(1d);b.set(2d);});}
 @Override public boolean onKey(int key,int action){return action==GLFW.GLFW_PRESS&&key==bind.get()&&swap();}
 @Override public boolean onMouse(int button,int action){return action==GLFW.GLFW_PRESS&&-100-button==bind.get()&&swap();}
 private boolean swap(){
  var mc=MinecraftClient.getInstance();var p=mc.player;
  if(p==null||mc.interactionManager==null||mc.currentScreen!=null)return false;
  int sync=p.playerScreenHandler.syncId;int from=mode.index()==0?p.getInventory().selectedSlot:a.i()-1;
  if(mode.index()<2)mc.interactionManager.clickSlot(sync,36+from,40,SlotActionType.SWAP,p);
  else if(a.i()!=b.i())mc.interactionManager.clickSlot(sync,36+a.i()-1,b.i()-1,SlotActionType.SWAP,p);
  return true;
 }
}
