package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.HudModule;
import dev.montana.hud.HudStyle;
import dev.montana.hud.HudKit;
import dev.montana.hud.DynamicIsland;
import dev.montana.hud.Cooldowns;
import dev.montana.render.*;
import dev.montana.util.Tracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import java.util.*;
public final class Modules {
 public static void registerAll(){
  ModuleManager.register(new ThemeModule());
  ModuleManager.register(new StyledInventory()).setEnabledSilent(true);
  ModuleManager.register(new InterfaceAnimations()).setEnabledSilent(true);
  ModuleManager.register(new Atmosphere());
  ModuleManager.register(new ScreenBokeh());
  ModuleManager.register(new ShaderPackModule());
  ModuleManager.register(new MotionBlur());
  ModuleManager.register(new Optimization());
  ModuleManager.register(new ArchiveSounds());
  ModuleManager.register(new HighFps());
  ModuleManager.register(new ScreenshotModule());
        ModuleManager.register(new Emotes()).setEnabledSilent(true);
  ModuleManager.register(new StreamerMode());
  ModuleManager.register(new DiscordPresence());
  ModuleManager.register(new ToggleSprint()).setEnabledSilent(true);
  ModuleManager.register(new Zoom());
  ModuleManager.register(new FreeLook());
  ModuleManager.register(new RenderTweaks());
  ModuleManager.register(new NoHurtCam());
  ModuleManager.register(new NoAnimations());
  ModuleManager.register(new AutoSettings());
  ModuleManager.register(new FastSwap());
  ModuleManager.register(new ElytraSwap());
  ModuleManager.register(new ItemBinds());
  ModuleManager.register(new FastExp());
  ModuleManager.register(new ItemScroller());
  ModuleManager.register(new SoundEffects());
  ModuleManager.register(new TickSync());
  ModuleManager.register(new CombatFeedback());
  ModuleManager.register(new BetterTab());
  ModuleManager.register(new BossBarTweaks());
  ModuleManager.register(new ScoreboardTweaks()).setEnabledSilent(true);
  ModuleManager.register(new TargetEsp());
  ModuleManager.register(new HitboxVisualizer());
  ModuleManager.register(new PlayerGlow());
  ModuleManager.register(new HitColor());
  ModuleManager.register(new Prediction());
  ModuleManager.register(new ItemZones());
  ModuleManager.register(new ChatTweaks());
  ModuleManager.register(new CustomHand());
  ModuleManager.register(new SwingAnimation());
  ModuleManager.register(new HandFx());
  ModuleManager.register(new KnifeSkinsModule());
  ModuleManager.register(new BlockOverlay());
  ModuleManager.register(new AspectRatio());
  ModuleManager.register(new ItemPhysics());
  ModuleManager.register(new WorldParticles());
  ModuleManager.register(new RealisticRain());
  ModuleManager.register(new WetFloor());
  ModuleManager.register(new TargetOrbit());
  ModuleManager.register(new Snowfall());
  ModuleManager.register(new Marks());
  ModuleManager.register(new PvpSafe()); PvpSafe.register();
  VisualEffects.register();
  SpatialModules.register();
  ModuleManager.register(new Cosmetics());
  ModuleManager.register(new DynamicIsland());
  ModuleManager.register(new dev.montana.hud.TargetHud()).setEnabledSilent(true);
  ModuleManager.register(new dev.montana.hud.MediaHud());
  ModuleManager.register(new Cooldowns());
  ModuleManager.register(new EffectNotify());
  ModuleManager.register(new ArmorAlert());
  for(String name:new String[]{"Watermark","Coordinates","Armor HUD","Potions","Inventory HUD","Keystrokes","Saturation","Low HP","Totem Bar","Keybinds"}) ModuleManager.register(new Widget(name));
  ModuleManager.register(new dev.montana.hud.HudIndicators());
  for(String name:dev.montana.hud.HudIndicators.NAMES) ModuleManager.register(new dev.montana.hud.HudStats(name));
  for(String n:new String[]{"Coordinates","Watermark"})ModuleManager.get(n).setEnabledSilent(true);
 }
 static class Widget extends HudModule {
  private final dev.montana.core.BoolSetting cpsShow;
  /** Watermark only: "Обычный" = one plate with dividers (Rain / Fantasy style), "Раздельный" = a small plate per part. */
  private final dev.montana.core.ModeSetting watermarkMode;
  private final dev.montana.core.NumberSetting watermarkSize;
  Widget(String n){super(n,"Перемещаемый виджет HUD","layout-dashboard",defaultX(n),defaultY(n));w=180;h=38;cpsShow=n.equals("Keystrokes")?bool("Показывать CPS",true):null;
   watermarkMode=n.equals("Watermark")?mode("Режим","Обычный","Обычный","Раздельный"):null;
   watermarkSize=n.equals("Watermark")?num("Размер",.7,1.2,.05,.85):null;}
  private static float defaultX(String n){return switch(n){case "Inventory HUD","Saturation","Low HP","Totem Bar" -> .77f; default -> .03f;};}
  private static float defaultY(String n){return switch(n){case "Watermark" -> .05f; case "Coordinates" -> .11f; case "Armor HUD" -> .18f; case "Potions" -> .35f; case "Keystrokes" -> .53f; case "Keybinds" -> .79f; case "Inventory HUD" -> .13f; case "Saturation" -> .32f; case "Low HP" -> .38f; case "Totem Bar" -> .44f; default -> .65f;};}
  private void header(String title,String icon) {Icons.draw(icon,16,19,14,Colors.accent());Font.SEMIBOLD.drawMid(title,29,19,14,0xffeef3fb);HudStyle.separator(12,35,w-24);}
  private static String keyLabel(net.minecraft.client.option.KeyBinding binding) {
   String k=binding.getBoundKeyTranslationKey();
   if(k.startsWith("key.keyboard."))return k.substring("key.keyboard.".length()).replace('.', ' ').replace('_',' ').toUpperCase(java.util.Locale.ROOT);
   if(k.equals("key.mouse.left"))return "LMB";if(k.equals("key.mouse.right"))return "RMB";if(k.equals("key.mouse.middle"))return "MMB";
   if(k.startsWith("key.mouse."))return "M"+k.substring("key.mouse.".length());
   return binding.isUnbound()?"—":binding.getBoundKeyLocalizedText().getString();
  }
  private final Map<String,Float> keyAnims=new HashMap<>();
  // Cached per widget: rebuilt a few times per second instead of every frame.
  private List<Module> boundCache=List.of(); private long boundAt;
  private List<Module> boundModules(){long now=System.currentTimeMillis();if(now>=boundAt){boundAt=now+250;var out=new ArrayList<Module>();for(Module m:ModuleManager.all())if(m.bind.get()!=KeySetting.NONE)out.add(m);boundCache=out;}return boundCache;}
  private int totemCache; private long totemAt;
  private int totems(net.minecraft.client.network.ClientPlayerEntity p){long now=System.currentTimeMillis();if(now>=totemAt){totemAt=now+200;int n=0;var inv=p.getInventory();for(int i=0;i<inv.size();i++){var st=inv.getStack(i);if(st.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING))n+=st.getCount();}totemCache=n;}return totemCache;}
  // Keystrokes: full-size square keys (32 + 4px gaps), taller mouse buttons with CPS and a real space bar.
  // Snow only dusts the exposed top edges (W, A, D) and is scaled to the key, so nothing looks squashed.
  private final java.util.ArrayDeque<Long> lmbClicks=new java.util.ArrayDeque<>(),rmbClicks=new java.util.ArrayDeque<>();
  private boolean lmbWas,rmbWas;
  private static int cps(java.util.ArrayDeque<Long> q,boolean down,boolean was){long now=System.currentTimeMillis();if(down&&!was)q.addLast(now);while(!q.isEmpty()&&now-q.peekFirst()>1000)q.pollFirst();return q.size();}
  private float keyBox(String id,float x,float y,float width,float height,boolean down,boolean cap){
   float a=Anim.to(keyAnims.getOrDefault(id,0f),down?1:0,14);keyAnims.put(id,a);
   float r=Math.min(4,Math.min(width,height)/2);
   float o=ThemeModule.I==null?.85f:ThemeModule.I.hudOpacity.f();
   R2D.rect(x,y,width,height,r,Colors.lerp(Colors.withAlphaF(0x101116,.30f+.35f*o),0x52ffffff,a));
   R2D.outline(x,y,width,height,r,1,Colors.withAlphaF(0xffffff,.09f+.16f*a));
   if(cap)HudStyle.snowCap(x,y,width,height,r);
   return a;
  }
  private void key(String id,float x,float y,float width,float height,String label,boolean down,boolean cap){
   float a=keyBox(id,x,y,width,height,down,cap);
   if(label.isEmpty())return;
   float fs=label.length()<=2?15:11;
   Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(label,fs,width-6),x+width/2,y+height/2,fs,Colors.lerp(0xffe9edf3,0xffffffff,a));
  }
  private void mouseKey(String id,float x,float y,float width,float height,String label,int clicks,boolean down){
   float a=keyBox(id,x,y,width,height,down,false);int c=Colors.lerp(0xffe9edf3,0xffffffff,a);boolean showCps=cpsShow!=null&&cpsShow.on();
   Font.SEMIBOLD.drawMidCentered(label,x+width/2,y+height/2-(showCps?5.5f:0),12.5f,c);
   if(showCps)Font.MEDIUM.drawMidCentered(clicks+" CPS",x+width/2,y+height/2+7.5f,9.5f,Colors.withAlphaF(c&0xffffff,.72f));
  }
  private void keystrokes(MinecraftClient mc){
   final float S=32,G=4,row=S+G,full=3*S+2*G,half=(full-G)/2,mouseH=34,spaceH=20,sy=2*row+mouseH+G;
   w=full;h=sy+spaceH;
   var o=mc.options;
   key("w",row,0,S,S,keyLabel(o.forwardKey),o.forwardKey.isPressed(),true);
   key("a",0,row,S,S,keyLabel(o.leftKey),o.leftKey.isPressed(),true);
   key("s",row,row,S,S,keyLabel(o.backKey),o.backKey.isPressed(),false);
   key("d",2*row,row,S,S,keyLabel(o.rightKey),o.rightKey.isPressed(),true);
   boolean l=o.attackKey.isPressed(),r=o.useKey.isPressed();
   int lc=cps(lmbClicks,l,lmbWas),rc=cps(rmbClicks,r,rmbWas);lmbWas=l;rmbWas=r;
   mouseKey("lmb",0,2*row,half,mouseH,"LMB",lc,l);
   mouseKey("rmb",half+G,2*row,half,mouseH,"RMB",rc,r);
   float a=keyBox("space",0,sy,full,spaceH,o.jumpKey.isPressed(),false);
   R2D.rect(full/2-16,sy+spaceH/2-1.25f,32,2.5f,1.25f,Colors.lerp(0xc8e9edf3,0xffffffff,a));
  }
  // Arcanic-format panels (HudKit): list panels for effects and binds, pill strips for the one-line readouts.
  private final HudKit.ListState listState=new HudKit.ListState();
  private final Map<String,Integer> fullDuration=new HashMap<>();
  private static final String[] ROMAN={"I","II","III","IV","V","VI","VII","VIII","IX","X"};
  private static boolean editing(){return MinecraftClient.getInstance().currentScreen instanceof dev.montana.gui.ClickGui gui&&gui.hudEditor();}
  private void size(float[] s){w=s[0];h=s[1];}
  private List<HudKit.Item> effects(net.minecraft.client.network.ClientPlayerEntity p){
   var out=new ArrayList<HudKit.Item>();var seen=new HashSet<String>();
   var list=new ArrayList<>(p.getStatusEffects());
   list.sort((a,b)->Boolean.compare(!a.getEffectType().value().isBeneficial(),!b.getEffectType().value().isBeneficial()));
   for(var e:list){
    String key=e.getEffectType().getIdAsString();seen.add(key);int ticks=e.getDuration();
    int full=Math.max(fullDuration.getOrDefault(key,0),ticks);fullDuration.put(key,full);
    String name=e.getEffectType().value().getName().getString()+(e.getAmplifier()>0?" "+(e.getAmplifier()<ROMAN.length?ROMAN[e.getAmplifier()]:String.valueOf(e.getAmplifier()+1)):"");
    boolean inf=e.isInfinite();
    out.add(new HudKit.Item(key,null,e.getEffectType(),name,inf?"∞":HudKit.clock(ticks/20),HudKit.TIMER_RING,inf?1:ticks/(float)Math.max(1,full),inf?-1:ticks/20f,false,e.getEffectType().value().isBeneficial()?"Положительные":"Отрицательные"));
   }
   fullDuration.keySet().retainAll(seen);
   if(out.isEmpty()&&editing())out.add(new HudKit.Item("sample",null,net.minecraft.entity.effect.StatusEffects.SPEED,"Скорость II","1:30",HudKit.TIMER_RING,.6f,90,false,null));
   return out;
  }
  private List<HudKit.Item> binds(){
   var out=new ArrayList<HudKit.Item>();
   for(var m:boundModules())out.add(new HudKit.Item(m.name,null,null,m.name,dev.montana.gui.ClickGui.keyName(m.bind.get()),HudKit.TIMER_NONE,0,-1,!m.isEnabled(),null));
   if(out.isEmpty()&&editing())out.add(new HudKit.Item("sample",null,null,"Zoom","C",HudKit.TIMER_NONE,0,-1,false,null));
   return out;
  }
  private static String direction(net.minecraft.client.network.ClientPlayerEntity p){return switch(p.getHorizontalFacing()){case NORTH->"С";case SOUTH->"Ю";case EAST->"В";default->"З";};}
  protected void draw(){
   var mc=MinecraftClient.getInstance();var p=mc.player;if(p==null)return;
   HudStyle.upgradeOnce();
   float sx=fx;
   switch(name){
    case "Keystrokes" -> keystrokes(mc);
    case "Potions" -> size(HudKit.list(listState,"flask-conical","Эффекты",effects(p),0,sx));
    case "Keybinds" -> size(HudKit.list(listState,"keyboard","Бинды",binds(),0,sx));
    case "Coordinates" -> {var parts=new ArrayList<HudKit.Part>();boolean hidden=StreamerMode.hideName();
     parts.add(new HudKit.Part("navigation",hidden?"••• ••• •••":p.getBlockX()+" "+p.getBlockY()+" "+p.getBlockZ(),direction(p)));
     parts.add(new HudKit.Part("gauge",String.format(java.util.Locale.ROOT,"%.1f",Math.hypot(p.getX()-p.prevX,p.getZ()-p.prevZ)*20),"бл/с"));
     size(HudKit.strip(parts,sx));}
    case "Watermark" -> {var parts=new ArrayList<HudKit.Part>();int ping=-1;
     if(mc.getNetworkHandler()!=null&&!mc.isInSingleplayer()){var entry=mc.getNetworkHandler().getPlayerListEntry(p.getUuid());if(entry!=null)ping=entry.getLatency();}
     parts.add(new HudKit.Part("M","Montana",""));
     parts.add(new HudKit.Part("cpu",String.valueOf(mc.getCurrentFps()),"FPS"));
     if(ping>=0)parts.add(new HudKit.Part("wifi",String.valueOf(ping),"мс"));
     parts.add(new HudKit.Part("clock",java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),""));
     size(HudKit.strip(parts,sx,watermarkSize.f(),!watermarkMode.is("Раздельный")));}
    case "Saturation" -> size(HudKit.strip(List.of(new HudKit.Part("apple",String.format(java.util.Locale.ROOT,"%.1f",p.getHungerManager().getSaturationLevel()),"насыщ.")),sx));
    case "Low HP" -> size(HudKit.strip(List.of(new HudKit.Part("heart",String.format(java.util.Locale.ROOT,"%.1f",p.getHealth()),"/ "+Math.round(p.getMaxHealth()))),sx));
    case "Totem Bar" -> size(HudKit.strip(List.of(new HudKit.Part("shield-check",String.valueOf(totems(p)),"тотемы")),sx));
    case "Armor HUD" -> {
     boolean anyArmor=false;for(var stack:p.getArmorItems())if(!stack.isEmpty())anyArmor=true;if(!anyArmor&&!editing())return;
     w=4*36+12;h=50;HudKit.panel(0,0,w,h,HudKit.RADIUS);int i=0;
     for(var st:p.getArmorItems()){float xx=6+(i++)*36;if(HudKit.plates())R2D.rect(xx,5,32,40,3,0x0dffffff);
      if(!st.isEmpty()){R2D.item(st,xx+7,8,18);if(st.isDamageable()){float k=(st.getMaxDamage()-st.getDamage())/(float)st.getMaxDamage();R2D.rect(xx+5,36,22,3,1.5f,0x26ffffff);R2D.rect(xx+5,36,22*k,3,1.5f,k<.2f?0xffff5a64:0xffffffff);Font.SEMIBOLD.drawMidCentered(Math.round(k*100)+"",xx+16,30.5f,7.5f,0xb3ffffff);}}
      else Icons.draw("shield",xx+16,22,11,0x40ffffff);}
     HudKit.glare(0,0,w,h,HudKit.RADIUS,sx);}
    case "Inventory HUD" -> {
     boolean minimal=!HudKit.plates();
     if(minimal){w=198;h=66;for(int i=0;i<27;i++)R2D.item(p.getInventory().getStack(i+9),(i%9)*22,(i/9)*22,19);return;}
     w=9*24+COLW+8;h=3*24+12;HudKit.panel(0,0,w,h,HudKit.RADIUS);HudKit.iconColumn("box",HudKit.COL,h);
     for(int i=0;i<27;i++){float xx=COLW+(i%9)*24, yy=6+(i/9)*24;R2D.rect(xx,yy,22,22,3,0x0dffffff);R2D.item(p.getInventory().getStack(i+9),xx+1.5f,yy+1.5f,19);}
     HudKit.glare(0,0,w,h,HudKit.RADIUS,sx);}
    default -> size(HudKit.strip(List.of(new HudKit.Part("activity",name,"")),sx));
   }
  }
  private static final float COLW=HudKit.COL+2;
 }
}
