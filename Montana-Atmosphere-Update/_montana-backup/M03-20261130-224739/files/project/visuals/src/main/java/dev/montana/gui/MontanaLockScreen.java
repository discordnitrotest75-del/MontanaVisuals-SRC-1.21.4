package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.render.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** First screen after launch: the Hello intro (skippable with Space / Enter / click), or the iOS-style clock when Hello is off. */
public final class MontanaLockScreen extends Screen {
 private static final DateTimeFormatter CLOCK_FORMAT=DateTimeFormatter.ofPattern("HH:mm");
 private static final String[] HELLO={"Привет","Hello","こんにちは"};
 private boolean leaving;private float transition;private final long opened=System.nanoTime();
 private final HelloIntro intro;
 public MontanaLockScreen(){
  super(Text.literal("Montana"));
  var t=dev.montana.modules.ThemeModule.I;
  intro=t==null||!t.hello.on()||t.animations.is("Выкл")?null:new HelloIntro(HELLO[t.menuLanguage.index()],t.menuMotion(),t.helloSound.on(),t.speed.f());
 }
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  R2D.uiScale=1;R2D.begin(ctx);
  try{
   float w=R2D.width(),h=R2D.height();
   if(!AnimatedWallpaper.draw(ctx,w,h))R2D.rect(0,0,w,h,0,0xff0e1420);
   R2D.rect(0,0,w,h,0,0x40060a12);
   if(dev.montana.modules.ThemeModule.I==null||dev.montana.modules.ThemeModule.I.menuSnow.on())MenuSnow.draw(w,h,1);
   if(intro!=null)intro.draw(w,h);
   else{
    if(leaving)transition=Anim.to(transition,1,8);
    float appear=Anim.easeOutCubic(Math.min(1f,(System.nanoTime()-opened)/900_000_000f)),a=(1-transition)*appear;
    R2D.alpha=a;
    String clock=LocalDateTime.now().format(CLOCK_FORMAT);
    float size=Math.min(112,h*.24f)*(1+.06f*transition);
    Font.ROUNDED.drawMidCentered(clock,w/2,h*.42f+14*(1-appear)-24*transition,size,0xf2ffffff);
    R2D.alpha=1;
   }
  }finally{R2D.end();}
  if(intro!=null?intro.done():leaving&&transition>.97f)client.setScreen(new MontanaTitleScreen());
 }
 private void leave(){if(intro!=null){intro.skip();return;}if(!leaving){leaving=true;dev.montana.util.Sounds.play("ui_open",1f);}}
 @Override public boolean mouseClicked(double mx,double my,int button){if(button==0){leave();return true;}return false;}
 @Override public boolean keyPressed(int key,int scan,int modifiers){
  if(key==GLFW.GLFW_KEY_SPACE||key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){leave();return true;}return false;
 }
 @Override public boolean shouldCloseOnEsc(){return false;}
}
