package dev.montana.hud;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import java.util.*;
/** Отображает реальные перезарядки, переданные игрой/сервером. */
public final class Cooldowns extends HudModule {
 private final Map<Identifier,ItemStack> cached=new LinkedHashMap<>();private long nextScan;private Object lastPlayer;
 @Override public void onDisable(){cached.clear();nextScan=0;lastPlayer=null;}
 public Cooldowns(){super("Cooldowns","Реальные перезарядки предметов в инвентаре","timer",.77f,.52f);}
 protected void draw(){var mc=MinecraftClient.getInstance();if(mc.player==null)return;var p=mc.player;var cooldown=p.getItemCooldownManager();if(lastPlayer!=p){cached.clear();nextScan=0;lastPlayer=p;}long now=System.nanoTime();if(now>=nextScan){nextScan=now+150_000_000L;cached.clear();for(int i=0;i<p.getInventory().size();i++){ItemStack stack=p.getInventory().getStack(i);if(!stack.isEmpty()&&cooldown.isCoolingDown(stack))cached.putIfAbsent(cooldown.getGroup(stack),stack);}ItemStack off=p.getOffHandStack();if(!off.isEmpty()&&cooldown.isCoolingDown(off))cached.putIfAbsent(cooldown.getGroup(off),off);}Map<Identifier,ItemStack> stacks=cached;boolean editing=mc.currentScreen instanceof dev.montana.gui.ClickGui gui&&gui.hudEditor();if(stacks.isEmpty()&&!editing)return;w=190;h=36+Math.max(1,stacks.size())*27;HudStyle.panel(0,0,w,h,10);Font.SEMIBOLD.drawMid("Cooldowns",12,17,13,0xffeef4ff);int i=0;for(ItemStack st:stacks.values()){float y=34+(i++)*27;float v=cooldown.getCooldownProgress(st,0);R2D.itemNoOverlay(st,10,y,21);Font.MEDIUM.drawMid(Font.MEDIUM.trim(st.getName().getString(),11,128),38,y+8,11,0xffe6f1ff);R2D.rect(38,y+19,140,3,1,0xff405066);R2D.rect(38,y+19,140*v,3,1,Colors.accent());}if(stacks.isEmpty())Font.MEDIUM.drawMid("Нет активных перезарядок",12,49,11,0xff8597a9);}
}
