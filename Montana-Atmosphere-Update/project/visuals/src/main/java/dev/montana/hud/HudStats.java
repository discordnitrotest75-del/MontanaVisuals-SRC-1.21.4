package dev.montana.hud;
import dev.montana.modules.ThemeModule;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;
/** Small draggable, opt-in readouts; click counts cover the last second. */
public final class HudStats extends HudModule {
 private static final ArrayDeque<Long> left=new ArrayDeque<>(),right=new ArrayDeque<>();
 private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm");
 private double lastReach=Double.NaN; private long reachTime;
 // Text is rebuilt ~10 times per second instead of every frame (no per-frame String.format / width measuring).
 private String cached=""; private float cachedWidth; private long nextRefresh;
 public HudStats(String name){super(name,"Перемещаемый информационный виджет", "activity", name.equals("Server IP")||name.equals("Memory")?.75f:.03f, switch(name){case "CPS"->.25f;case "Ping"->.29f;case "Clock"->.33f;case "Speed"->.37f;case "Direction"->.41f;case "Server IP"->.24f;default->.28f;});}
 public static void click(int button,int action){var mc=MinecraftClient.getInstance();if(action!=1||mc.currentScreen!=null||mc.player==null)return;ArrayDeque<Long> q=button==0?left:button==1?right:null;if(q!=null){clicks(q);if(q.size()<100)q.addLast(System.currentTimeMillis());}}
 private static int clicks(ArrayDeque<Long> q){long now=System.currentTimeMillis();while(!q.isEmpty()&&now-q.peekFirst()>1000)q.removeFirst();return q.size();}
 @Override public void onAttack(net.minecraft.entity.Entity target){
  var mc=MinecraftClient.getInstance();
  if(mc.player!=null && mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit && hit.getEntity()==target){
   lastReach=hit.getPos().distanceTo(mc.player.getEyePos()); reachTime=System.currentTimeMillis();
  }
 }
 @Override protected void draw(){var mc=MinecraftClient.getInstance();var p=mc.player;if(p==null)return;long now=System.currentTimeMillis();if(now>=nextRefresh){nextRefresh=now+100;cached=text(mc,p);}
  // Arcanic-style pill: icon, value, softer label (HudKit); bare in "Минимализм".
  String v=cached;int cut=v.indexOf("  ");String label=cut>0?v.substring(0,cut):"",value=cut>0?v.substring(cut+2):v;
  float[] s=HudKit.strip(java.util.List.of(new HudKit.Part(icon(),value,label.equals("CPS")||label.equals("Ping")?label:"")),fx);w=s[0];h=s[1];
 }
 private String icon(){return switch(name){case "FPS"->"cpu";case "CPS"->"mouse";case "Ping"->"wifi";case "Clock"->"clock";case "Speed"->"gauge";case "Direction"->"compass";case "Server IP"->"signal";case "Memory"->"cpu";case "Reach"->"crosshair";case "Item Counter"->"box";case "Resource Pack"->"package";default->"activity";};}
 private String text(MinecraftClient mc,net.minecraft.client.network.ClientPlayerEntity p){return switch(name){
  case "FPS" -> dev.montana.modules.HighFps.fpsLabel(mc.getCurrentFps());
  case "CPS" -> "CPS  "+clicks(left)+" / "+clicks(right);
  case "Ping" -> {var n=mc.getNetworkHandler();var e=n==null?null:n.getPlayerListEntry(p.getUuid());yield "Ping  "+(e==null||mc.isInSingleplayer()?"—":e.getLatency()+" ms");}
  case "Reach" -> "Дистанция (клиент)  "+(Double.isNaN(lastReach)||System.currentTimeMillis()-reachTime>10000?"—":String.format(Locale.ROOT,"%.2f б",lastReach));
  case "Clock" -> "Время  "+LocalTime.now().format(CLOCK);
  case "Speed" -> String.format(Locale.ROOT,"Скорость  %.1f б/с",Math.hypot(p.getX()-p.prevX,p.getZ()-p.prevZ)*20);
  case "Item Counter" -> {var held=p.getMainHandStack(); if(held.isEmpty())yield "Предмет  —"; int total=0; for(int i=0;i<p.getInventory().size();i++){var stack=p.getInventory().getStack(i);if(stack.isOf(held.getItem()))total+=stack.getCount();} yield held.getName().getString()+"  ×"+total;}
  case "Direction" -> "Направление  "+p.getHorizontalFacing().asString().toUpperCase(Locale.ROOT);
  case "Server IP" -> "Сервер  "+(mc.isInSingleplayer()?"Одиночная игра":mc.getCurrentServerEntry()==null?"—":mc.getCurrentServerEntry().address);
  case "Resource Pack" -> {var packs=mc.getResourcePackManager().getEnabledProfiles().stream().filter(profile->!profile.isRequired()).toList();yield "Ресурспак  "+(packs.isEmpty()?"Стандартный":packs.get(packs.size()-1).getDisplayName().getString());}
  case "Memory" -> {Runtime r=Runtime.getRuntime();yield "Память  "+((r.totalMemory()-r.freeMemory())/(1024*1024))+" МБ";}
  default -> name;
 };
 }
}
