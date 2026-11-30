package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.AtmosphereMath;
import dev.montana.render.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
/** Lens artefacts live in normalized screen coordinates, NEVER in the sky or world. */
public final class ScreenBokeh extends Module {
 public static ScreenBokeh I;
 private static final Identifier ATLAS=Identifier.of("montana","textures/misc/lens_bokeh.png");
 private final NumberSetting amount=num("Количество бликов",4,40,1,22),strength=num("Сила бликов",0,1,.025,.30),size=num("Размер бликов",.5,5,.05,1.7);
 private final ModeSetting shape=mode("Форма бликов","Смешанная","Смешанная","Кольца","Мягкие диски");
 private final NumberSetting drift=num("Движение линзы",0,1,.05,.2);
 private final ColorSetting tint=color("Цвет линзы",ColorSetting.Mode.CUSTOM,0xffffdf9b);
 private final BoolSetting hideGui=bool("Скрывать в меню",true),hideF1=bool("Скрывать вместе с HUD",false);
 public ScreenBokeh(){super("Screen Bokeh","Блики на линзе: закреплены на экране, не в небе",Category.VISUALS,"sun");I=this;}
 public void golden(){strength.set(.50);amount.set(24.0);size.set(1.2);tint.set(0xffffdfa0);setEnabled(true);}
 public static void draw(DrawContext ctx,float partial){
  var self=I;var mc=MinecraftClient.getInstance();if(self==null||!self.isEnabled()||mc.world==null||mc.player==null||mc.isPaused()||(self.hideGui.on()&&mc.currentScreen!=null)||(self.hideF1.on()&&mc.options.hudHidden))return;
  float saved=R2D.uiScale;R2D.uiScale=1;R2D.begin(ctx);
  try{self.drawLens();}finally{R2D.end();R2D.uiScale=saved;}
 }
 private void drawLens(){
  float w=R2D.width(),h=R2D.height(),k=strength.f();if(k<.005f)return;
  int n=Math.max(4,Math.round(amount.f()*Optimization.fxScale()));float t=dev.montana.Montana.time();int color=tint.get();
  R2D.spritesBegin(ATLAS);
  try{
   R2D.sprite(w*.56f,h*.39f,h*.16f,0,1,.5f,0,.75f,1,Colors.mulAlpha(color,k*.34f));
   for(int i=0;i<n;i++){
    float r=h*(.016f+AtmosphereMath.random(i,8)*.052f)*size.f();
    float pulse=.86f+.14f*(float)Math.sin(t*.30f+i*1.7f);int cell=shape.is("Кольца")?0:shape.is("Мягкие диски")?1:i%3==0?0:1;
    R2D.sprite(w*(AtmosphereMath.lensX(i)+.008f*drift.f()*(float)Math.sin(t*.17+i)),h*(AtmosphereMath.lensY(i)+.012f*drift.f()*(float)Math.cos(t*.13+i)),r,i*.71f,1,(cell*256+.5f)/1024f,.5f/256f,((cell+1)*256-.5f)/1024f,255.5f/256f,Colors.mulAlpha(color,k*pulse*(.12f+AtmosphereMath.random(i,4)*.40f)));
   }
  }finally{R2D.spritesEnd();}
 }
}
