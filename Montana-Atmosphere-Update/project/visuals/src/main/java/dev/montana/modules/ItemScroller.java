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
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import java.util.HashSet;
import java.util.Set;
/** Hold Shift + LMB and drag across slots to quick-move every stack you pass over. */
public final class ItemScroller extends Module {
 public static ItemScroller I;
 private static final Set<Integer> done=new HashSet<>();
 public ItemScroller(){super("Item Scroller","Shift + ЛКМ и проведи по слотам — быстрый перенос предметов",Category.UTILITIES,"box");I=this;}
 public static void onFrame(ScreenHandler h,Slot s){
  var mc=MinecraftClient.getInstance();
  if(I==null||!I.isEnabled()||mc.player==null||mc.interactionManager==null||h==null){done.clear();return;}
  long win=mc.getWindow().getHandle();
  boolean shift=InputUtil.isKeyPressed(win,GLFW.GLFW_KEY_LEFT_SHIFT)||InputUtil.isKeyPressed(win,GLFW.GLFW_KEY_RIGHT_SHIFT);
  boolean lmb=GLFW.glfwGetMouseButton(win,GLFW.GLFW_MOUSE_BUTTON_LEFT)==GLFW.GLFW_PRESS;
  if(!shift||!lmb){done.clear();return;}
  if(s==null||done.contains(s.id))return;
  done.add(s.id);
  if(!s.hasStack()||!h.getCursorStack().isEmpty())return;
  mc.interactionManager.clickSlot(h.syncId,s.id,0,SlotActionType.QUICK_MOVE,mc.player);
 }
}
