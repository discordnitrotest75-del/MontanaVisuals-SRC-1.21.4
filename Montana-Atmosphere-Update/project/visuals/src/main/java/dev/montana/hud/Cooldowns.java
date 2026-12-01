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
 private final HudKit.ListState listState=new HudKit.ListState();
 private final Map<Identifier,float[]> seen=new HashMap<>(); // first progress, first time (s)
 protected void draw(){var mc=MinecraftClient.getInstance();if(mc.player==null)return;var p=mc.player;var cooldown=p.getItemCooldownManager();if(lastPlayer!=p){cached.clear();nextScan=0;lastPlayer=p;}long now=System.nanoTime();if(now>=nextScan){nextScan=now+150_000_000L;cached.clear();for(int i=0;i<p.getInventory().size();i++){ItemStack stack=p.getInventory().getStack(i);if(!stack.isEmpty()&&cooldown.isCoolingDown(stack))cached.putIfAbsent(cooldown.getGroup(stack),stack);}ItemStack off=p.getOffHandStack();if(!off.isEmpty()&&cooldown.isCoolingDown(off))cached.putIfAbsent(cooldown.getGroup(off),off);}
  boolean editing=mc.currentScreen instanceof dev.montana.gui.ClickGui gui&&gui.hudEditor();
  float t=System.nanoTime()/1e9f;List<HudKit.Item> items=new ArrayList<>();
  seen.keySet().retainAll(cached.keySet());
  for(var e:cached.entrySet()){ItemStack st=e.getValue();float v=cooldown.getCooldownProgress(st,0);
   float[] first=seen.computeIfAbsent(e.getKey(),k->new float[]{v,t});
   // seconds left from how fast the bar has moved since we first saw it
   float moved=first[0]-v,sec=moved>.02f?v*(t-first[1])/moved:-1;
   items.add(new HudKit.Item(e.getKey().toString(),st,null,st.getName().getString(),sec<0?"…":String.format(Locale.ROOT,"%.1fс",sec),HudKit.TIMER_BAR,v,sec,false,null));}
  if(items.isEmpty()&&editing)items.add(new HudKit.Item("sample",new ItemStack(net.minecraft.item.Items.ENDER_PEARL),null,"Жемчуг Эндера","0.8с",HudKit.TIMER_BAR,.6f,.8f,false,null));
  float[] s=HudKit.list(listState,"timer","Кулдауны",items,0,fx);w=s[0];h=s[1];
 }
}
