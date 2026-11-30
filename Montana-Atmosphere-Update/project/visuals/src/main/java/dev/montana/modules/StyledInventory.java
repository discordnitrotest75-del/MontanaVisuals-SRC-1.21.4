package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.*;
import net.minecraft.client.gui.DrawContext;

/** Cosmetic-only styling: vanilla still handles slots, items and clicks. */
public final class StyledInventory extends Module {
 public static StyledInventory I;
 public final BoolSetting inventory=bool("Инвентарь выживания",true), hotbar=bool("Нижняя панель",true);
 public final ModeSetting hotbarStyle=mode("Стиль нижней панели","Матовый","Матовый","Liquid Glass");
 public final NumberSetting glassOpacity=num("Непрозрачность стекла панели",.12,.7,.02,.24);
 public final BoolSetting animations=bool("Анимация инвентаря и панели",true);
 private final NumberSetting animationSpeed=num("Скорость анимации инвентаря",.5,2,.1,1);
 private static Object inventoryScreen; private static long inventoryOpened,lastHotbar; private static float selectedX=Float.NaN,selectionPulse;
 public StyledInventory(){super("Custom Inventory","Матовый инвентарь и нижняя панель; механика остаётся ванильной",Category.VISUALS,"box");I=this;hotbarStyle.visibleIf(hotbar::on);glassOpacity.visibleIf(()->hotbar.on()&&hotbarStyle.is("Liquid Glass"));}
 private static float oldScale;
 private static void begin(DrawContext c){oldScale=R2D.uiScale;R2D.uiScale=1;R2D.begin(c);R2D.scale(R2D.mx(1));}
 private static void end(){R2D.end();R2D.uiScale=oldScale;}
 private static void slot(float x,float y,float a){R2D.rect(x,y,18,18,3,Colors.lerp(0xff1d2228,0xff252a30,a));R2D.outline(x,y,18,18,3,.65f,Colors.mulAlpha(0x65767b82,.35f+.65f*a));}
 private static float appear(int index){if(I==null||!I.animations.on())return 1;float t=(System.nanoTime()-inventoryOpened)/1e9f*I.animationSpeed.f();return Anim.easeOutCubic((t-index*.008f)/.24f);}
 private static void slot(float x,float y){slot(x,y,1);}
 public static void inventory(DrawContext c,int x,int y,int w,int h){
  Object current=net.minecraft.client.MinecraftClient.getInstance().currentScreen;if(current!=inventoryScreen){inventoryScreen=current;inventoryOpened=System.nanoTime();}
  float intro=appear(0);begin(c);try{
   R2D.shadow(x,y+1,w,h,8,8,Colors.mulAlpha(0x88000000,.6f+.4f*intro));R2D.rectV(x,y,w,h,8,Colors.lerp(0xff303438,0xff3a3d41,intro),0xff202226);R2D.outline(x,y,w,h,8,.8f,Colors.lerp(0xff50555a,0xff767a7f,intro));
   R2D.rect(x+25,y+7,51,72,4,0xff1b1e22);R2D.outline(x+25,y+7,51,72,4,.6f,0xff555b61);
   for(int i=0;i<4;i++)slot(x+7,y+7+i*18);
   slot(x+76,y+61);
   for(int row=0;row<2;row++)for(int col=0;col<2;col++)slot(x+97+col*18,y+17+row*18);
   slot(x+153,y+27);
   R2D.line(x+135,y+36,x+148,y+36,1,0xff9a9fa6);R2D.line(x+145,y+33,x+148,y+36,1,0xff9a9fa6);R2D.line(x+145,y+39,x+148,y+36,1,0xff9a9fa6);
   for(int row=0;row<3;row++)for(int col=0;col<9;col++)slot(x+7+col*18,y+83+row*18,appear(row*9+col));
   for(int col=0;col<9;col++)slot(x+7+col*18,y+141,appear(27+col));
  }finally{end();}
 }
 public static boolean wantsGlass(){return I!=null&&I.isEnabled()&&I.hotbar.on()&&I.hotbarStyle.is("Liquid Glass");}
 private static void panel(float x,float y,float w,float h,float radius){
  if(wantsGlass()){
   int tint=Colors.withAlphaF(0x17222d,I.glassOpacity.f());
   if(Blur.ready())R2D.glass(x,y,w,h,radius,tint,2.5f,.32f);
   else R2D.rectV(x,y,w,h,radius,tint,Colors.withAlphaF(0x080e17,Math.min(.85f,I.glassOpacity.f()+.10f)));
   R2D.outline(x,y,w,h,radius,.7f,0x68ffffff);
   R2D.rect(x+radius,y+.8f,Math.max(0,w-radius*2),.6f,.3f,0x58ffffff);
  }else{R2D.rectV(x,y,w,h,radius,0xee424548,0xee222427);R2D.outline(x,y,w,h,radius,.7f,0xff777a7e);}
 }
 public static void hotbar(DrawContext c,String path,int x,int y,int w,int h){
  // Capture once BEFORE drawing the bar; do not blur already rendered icons or HUD panels.
  if(path.equals("hud/hotbar")&&wantsGlass()){c.draw();Blur.capture();}
  begin(c);try{
   if(path.equals("hud/hotbar")){
    R2D.shadow(x,y+1,w,h,5,6,wantsGlass()?0x30000000:0x80000000);panel(x,y,w,h,5);
    for(int i=0;i<9;i++){float sx=x+1+i*20;R2D.rect(sx+1,y+2,19,18,3,wantsGlass()?0x1120252a:0x6620252a);if(i>0)R2D.rect(sx,y+4,.5f,14,0,0x55777d82);}
   }else if(path.equals("hud/hotbar_selection")){
    long now=System.nanoTime();if(!I.animations.on()||Float.isNaN(selectedX)||now-lastHotbar>750_000_000L)selectedX=x;
    if(I.animations.on()){float distance=Math.abs(x-selectedX);if(distance>.5f)selectionPulse=Math.min(1,selectionPulse+Anim.dt()*6);else selectionPulse=Anim.to(selectionPulse,0,7*I.animationSpeed.f());selectedX=Anim.to(selectedX,x,16*I.animationSpeed.f());}else selectionPulse=0;lastHotbar=now;
    R2D.rect(selectedX+1,y+1,w-2,h-2,4,Colors.lerp(0x557f8589,0x889aa5ae,selectionPulse));R2D.outline(selectedX+1,y+1,w-2,h-2,4,1.2f,0xffd6d8d9);
   }else{
    // Vanilla offhand textures are 29x24, but the item is still 16x16.
    // Left icon: x+3; right icon: x+10. Keep 2 px padding on either side.
    float slotX=x+(path.equals("hud/hotbar_offhand_left")?1:8);
    panel(slotX,y+1,20,20,4);
   }
  }finally{end();}
 }
}
