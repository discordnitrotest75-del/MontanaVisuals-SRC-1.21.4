package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.HudModule;
import dev.montana.hud.HudStyle;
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
  for(String name:new String[]{"Coordinates","Armor HUD","Potions","Inventory HUD","Keystrokes","Saturation","Low HP","Totem Bar","Keybinds"}) ModuleManager.register(new Widget(name));
  ModuleManager.register(new dev.montana.hud.HudIndicators());
  for(String name:dev.montana.hud.HudIndicators.NAMES) ModuleManager.register(new dev.montana.hud.HudStats(name));
  for(String n:new String[]{"Coordinates"})ModuleManager.get(n).setEnabledSilent(true);
 }
 static class Widget extends HudModule {
  private final dev.montana.core.BoolSetting cpsShow;
  Widget(String n){super(n,"Перемещаемый виджет HUD","layout-dashboard",defaultX(n),defaultY(n));w=180;h=38;cpsShow=n.equals("Keystrokes")?bool("Показывать CPS",true):null;}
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
   float r=Math.min(7,Math.min(width,height)/2);
   R2D.shadow(x,y+1.5f,width,height,r,4,Colors.withAlphaF(0x000000,.16f*(1-a)));
   R2D.rect(x,y,width,height,r,Colors.lerp(0x660c0f14,0xebf4f6fa,a));
   R2D.outline(x,y,width,height,r,1,Colors.withAlphaF(0xffffff,.09f*(1-a)));
   if(cap)HudStyle.snowCap(x,y,width,height,r);
   return a;
  }
  private void key(String id,float x,float y,float width,float height,String label,boolean down,boolean cap){
   float a=keyBox(id,x,y,width,height,down,cap);
   if(label.isEmpty())return;
   float fs=label.length()<=2?15:11;
   Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(label,fs,width-6),x+width/2,y+height/2,fs,Colors.lerp(0xffe9edf3,0xff101318,a));
  }
  private void mouseKey(String id,float x,float y,float width,float height,String label,int clicks,boolean down){
   float a=keyBox(id,x,y,width,height,down,false);int c=Colors.lerp(0xffe9edf3,0xff101318,a);boolean showCps=cpsShow!=null&&cpsShow.on();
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
   R2D.rect(full/2-16,sy+spaceH/2-1.25f,32,2.5f,1.25f,Colors.lerp(0xc8e9edf3,0xff101318,a));
  }
  private boolean drawMinimal(MinecraftClient mc,net.minecraft.client.network.ClientPlayerEntity p){
   switch(name){
    case "Keystrokes" -> {keystrokes(mc);return true;}
    case "Armor HUD" -> {w=144;h=30;int i=0;for(var st:p.getArmorItems()){if(!st.isEmpty())R2D.item(st,(i++)*35,2,25);}return true;}
    case "Inventory HUD" -> {w=198;h=66;for(int i=0;i<27;i++)R2D.item(p.getInventory().getStack(i+9),(i%9)*22,(i/9)*22,19);return true;}
    case "Potions" -> {var effects=p.getStatusEffects();w=180;h=Math.max(20,effects.size()*20);int i=0;for(var e:effects){float y=10+20*i++;int seconds=Math.max(0,e.getDuration()/20);String t=e.getDuration()<0?"∞":String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);int col=0xff000000|e.getEffectType().value().getColor();Icons.draw("sparkles",8,y,11,col);Font.MEDIUM.drawMid(Font.MEDIUM.trim(e.getEffectType().value().getName().getString()+" "+(e.getAmplifier()+1),12,125),18,y,12,0xffeef4ff);Font.MEDIUM.drawMidRight(t,w,y,11,0xffc5cddd);}return true;}
    case "Keybinds" -> {var bound=boundModules();w=160;h=Math.max(20,bound.size()*19);int i=0;for(var m:bound){float y=10+19*i++;Font.MEDIUM.drawMid(m.name,0,y,12,m.isEnabled()?0xffeef4ff:0xffaab5c5);int k=m.bind.get();String label=k<0?"Mouse "+(-100-k+1):org.lwjgl.glfw.GLFW.glfwGetKeyName(k,0);if(label==null)label="Key "+k;Font.MEDIUM.drawMidRight(label.toUpperCase(java.util.Locale.ROOT),w,y,11,0xffc5cddd);}return true;}
    case "Coordinates","Saturation","Low HP","Totem Bar" -> {String value=switch(name){case "Coordinates"->String.format(java.util.Locale.ROOT,"XYZ  %d  %d  %d",p.getBlockX(),p.getBlockY(),p.getBlockZ());case "Saturation"->String.format(java.util.Locale.ROOT,"Saturation  %.1f",p.getHungerManager().getSaturationLevel());case "Low HP"->String.format(java.util.Locale.ROOT,"Здоровье  %.1f / %.1f",p.getHealth(),p.getMaxHealth());default->{yield "Totems  "+totems(p);}};w=Font.MEDIUM.width(value,14)+6;h=20;Font.MEDIUM.drawMid(value,3,10,14,0xffeef4ff);return true;}
    default -> {return false;}
   }
  }
  protected void draw(){
   var mc=MinecraftClient.getInstance();var p=mc.player;if(p==null)return;
   boolean minimal=ThemeModule.I!=null&&ThemeModule.I.hudStyle.is("Минимализм");
   if(minimal && drawMinimal(mc,p)) return;
   if(name.equals("Keystrokes")){keystrokes(mc);return;}
   if(name.equals("Potions")){
    var effects=p.getStatusEffects();if(effects.isEmpty() && !(mc.currentScreen instanceof dev.montana.gui.ClickGui gui && gui.hudEditor()))return;w=220;h=44+Math.max(1,effects.size())*26;HudStyle.panel(0,0,w,h,10);header("Эффекты","droplet");int row=0;
    for(var e:effects){int col=0xff000000|e.getEffectType().value().getColor(),ticks=e.getDuration(),seconds=Math.max(0,ticks/20);String t=ticks<0?"∞":String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);float yy=43+(row++)*26;R2D.rect(10,yy,200,22,5,0x661c2430);R2D.rect(10,yy+3,2,16,1,col);Icons.draw("sparkles",21,yy+11,11,col);String label=e.getEffectType().value().getName().getString()+" "+(e.getAmplifier()+1);Font.MEDIUM.drawMid(Font.MEDIUM.trim(label,12,134),31,yy+11,12,0xffe8f0fa);Font.MEDIUM.drawMidRight(t,201,yy+11,11,0xff97abc1);}
    if(effects.isEmpty())Font.MEDIUM.drawMid("Нет активных эффектов",12,55,12,0xff8597a9);return;
   }
   if(name.equals("Keybinds")){
    var bound=boundModules();w=200;h=44+Math.max(1,bound.size())*23;HudStyle.panel(0,0,w,h,10);header("Keybinds","keyboard");int row=0;
    for(var m:bound){float yy=47+(row++)*23;Font.MEDIUM.drawMid(m.name,12,yy+5,12,m.isEnabled()?0xffeaf4ff:0xff8192a3);int k=m.bind.get();String keyName=k<0?"Mouse "+(-100-k+1):org.lwjgl.glfw.GLFW.glfwGetKeyName(k,0);if(keyName==null)keyName="Key "+k;Font.MEDIUM.drawMidRight(keyName.toUpperCase(java.util.Locale.ROOT),w-12,yy+5,11,0xffaac4df);}
    if(bound.isEmpty())Font.MEDIUM.drawMid("Нет назначенных клавиш",12,55,12,0xff8597a9);return;
   }
   if(name.equals("Armor HUD")){
    boolean anyArmor=false;for(var stack:p.getArmorItems())if(!stack.isEmpty())anyArmor=true;if(!anyArmor && !(mc.currentScreen instanceof dev.montana.gui.ClickGui gui && gui.hudEditor()))return;w=214;h=104;HudStyle.panel(0,0,w,h,10);header("Броня","shield");int i=0;
    for(var st:p.getArmorItems()){float xx=12+(i++)*49;R2D.rect(xx,42,43,45,6,0x661c2430);if(!st.isEmpty()){R2D.item(st,xx+11,44,21);String val=st.isDamageable()?Math.max(0,Math.round(100f*(st.getMaxDamage()-st.getDamage())/st.getMaxDamage()))+"%":"—";Font.MEDIUM.drawMidCentered(val,xx+21.5f,78,10,0xffa9c2da);}else Font.MEDIUM.drawMidCentered("—",xx+21.5f,65,12,0xff506174);}
    return;
   }
   if(name.equals("Inventory HUD")){
    w=240;h=122;HudStyle.panel(0,0,w,h,10);header("Инвентарь","box");for(int i=0;i<27;i++){float xx=12+(i%9)*24, yy=42+(i/9)*24;R2D.rect(xx,yy,22,22,4,0x661c2430);R2D.item(p.getInventory().getStack(i+9),xx+1.5f,yy+1.5f,19);}return;
   }
   if(name.equals("Watermark")){
    int ping=-1;if(mc.getNetworkHandler()!=null){var entry=mc.getNetworkHandler().getPlayerListEntry(p.getUuid());if(entry!=null)ping=entry.getLatency();}
    String fps=HighFps.fpsLabel(mc.getCurrentFps()),latency=ping>=0?ping+" ms":"— ms";
    w=238;h=34;R2D.rect(0,0,w,h,17,0xd91b1b25);R2D.outline(0,0,w,h,17,1,0x3affffff);PixelLogo.draw(11,11,12,Colors.accent());Font.SEMIBOLD.drawMid("MONTANA",29,17,11,0xfff5f2fb);
    R2D.rect(100,8,1,18,0,0x48ffffff);Font.MEDIUM.drawMid(fps,109,17,11,0xffe7e4ef);R2D.rect(165,8,1,18,0,0x48ffffff);Font.MEDIUM.drawMid(latency,175,17,11,0xffe7e4ef);return;
   }
   String value=switch(name){
    case "Watermark" -> "MONTANA   •   "+HighFps.fpsLabel(mc.getCurrentFps());
    case "Coordinates" -> String.format(java.util.Locale.ROOT,"XYZ  %d  %d  %d",p.getBlockX(),p.getBlockY(),p.getBlockZ());
    case "Saturation" -> String.format(java.util.Locale.ROOT,"Saturation  %.1f",p.getHungerManager().getSaturationLevel());
    case "Low HP" -> String.format(java.util.Locale.ROOT,"Здоровье  %.1f / %.1f",p.getHealth(),p.getMaxHealth());
    case "Totem Bar" -> {yield "Totems  "+totems(p);}
    default -> name;
   };
   w=Math.max(160,Font.MEDIUM.width(value,15)+44);h=38;HudStyle.panel(0,0,w,h,10);if(name.equals("Watermark"))PixelLogo.draw(12,13,12,Colors.accent());else R2D.circle(17,h/2,3,Colors.accent());Font.MEDIUM.drawMid(value,30,h/2,14,0xffeef4ff);
  }
 }
}
