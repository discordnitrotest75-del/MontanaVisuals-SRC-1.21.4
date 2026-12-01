package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.render.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** iOS-style lock screen: only the clock over the blurred winter wallpaper. Space / Enter / click opens the menu. */
public final class MontanaLockScreen extends Screen {
 private static final DateTimeFormatter CLOCK_FORMAT=DateTimeFormatter.ofPattern("HH:mm");
 private boolean leaving;private float transition;private final long opened=System.nanoTime();
 public MontanaLockScreen(){super(Text.literal("Montana"));}
 @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
  R2D.uiScale=1;R2D.begin(ctx);
  try{
   float w=R2D.width(),h=R2D.height();
   if(!AnimatedWallpaper.draw(ctx,w,h))R2D.rect(0,0,w,h,0,0xff0e1420);
   R2D.rect(0,0,w,h,0,0x40060a12);
   if(dev.montana.modules.ThemeModule.I==null||dev.montana.modules.ThemeModule.I.menuSnow.on())MenuSnow.draw(w,h,1);
   if(leaving)transition=Anim.to(transition,1,8);
   float intro=Anim.easeOutCubic(Math.min(1f,(System.nanoTime()-opened)/900_000_000f)),a=(1-transition)*intro;
   R2D.alpha=a;
   String clock=LocalDateTime.now().format(CLOCK_FORMAT);
   float size=Math.min(112,h*.24f)*(1+.06f*transition);
   Font.ROUNDED.drawMidCentered(clock,w/2,h*.42f+14*(1-intro)-24*transition,size,0xf2ffffff);
   float pulse=.35f+.25f*(float)Math.sin(System.nanoTime()/700_000_000.0);
   R2D.alpha=a*pulse;
   Font.MEDIUM.drawMidCentered("пробел",w/2,h-34,11,0xffffffff);
   R2D.alpha=1;
  }finally{R2D.end();}
  if(leaving&&transition>.97f)client.setScreen(new MontanaTitleScreen());
 }
 private void leave(){if(!leaving){leaving=true;dev.montana.util.Sounds.play("ui_open",1f);}}
 @Override public boolean mouseClicked(double mx,double my,int button){if(button==0){leave();return true;}return false;}
 @Override public boolean keyPressed(int key,int scan,int modifiers){
  if(key==GLFW.GLFW_KEY_SPACE||key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){leave();return true;}return false;
 }
 @Override public boolean shouldCloseOnEsc(){return false;}
}
