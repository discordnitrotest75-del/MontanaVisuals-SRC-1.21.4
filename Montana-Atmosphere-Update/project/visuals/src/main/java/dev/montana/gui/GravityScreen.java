package dev.montana.gui;
import dev.montana.modules.WorldParticles;
import dev.montana.render.*;
import dev.montana.core.ConfigManager;
import net.minecraft.client.gui.screen.Screen;
/** Drag the vector tip in the world X/Y plane; Z is an independent axis. */
public final class GravityScreen extends MiniScreen {
 private final WorldParticles module;
 public GravityScreen(Screen parent,WorldParticles module){super("Гравитация частиц",parent);this.module=module;}
 protected void draw(float sw,float sh){
  float w=Math.min(520,sw-32),h=Math.min(330,sh-32),x=(sw-w)/2,y=(sh-h)/2;
  window(x,y,w,h,"Гравитация частиц",this::close);
  float size=Math.min(h-88,w*.48f),gx=x+20,gy=y+55,cx=gx+size/2,cy=gy+size/2;
  R2D.rect(gx,gy,size,size,8,0xff11141d);R2D.outline(gx,gy,size,size,8,1,0x44ffffff);
  for(int i=1;i<4;i++){R2D.rect(gx+size*i/4,gy,1,size,0,0x14ffffff);R2D.rect(gx,gy+size*i/4,size,1,0,0x14ffffff);}
  R2D.line(gx,cy,gx+size,cy,1,0x66ffffff);R2D.line(cx,gy,cx,gy+size,1,0x66ffffff);
  float px=cx+module.gravityX.f()*size*.46f,py=cy+module.gravityY().f()*size*.46f;
  R2D.line(cx,cy,px,py,2,Colors.accent());R2D.circle(px,py,6,0xffffffff);
  drag(gx,gy,size,size,p->{module.gravityX.set(Math.max(-1,Math.min(1,(p[0]-cx)/(size*.46))));module.gravityY().set(Math.max(-1,Math.min(1,(p[1]-cy)/(size*.46))));});
  Font.MEDIUM.drawMidCentered("← X →",cx,gy+size+14,11,TEXT2);
  float sx=gx+size+24,sy=gy;Font.MEDIUM.drawMid("Перетащите точку мышью",sx,sy+7,11,TEXT);
  Font.MEDIUM.drawMid("Вниз = падение",sx,sy+26,10,TEXT2);Font.MEDIUM.drawMid("Вверх = подъём",sx,sy+43,10,TEXT2);
  slider(module.gravityX,"Ось X",sx,sy+67,w-size-64);slider(module.gravityY(),"Вниз / вверх",sx,sy+100,w-size-64);slider(module.gravityZ,"Ось Z",sx,sy+133,w-size-64);
  button("Сброс",sx,sy+174,90,23,false,()->{module.gravityX.set(0.0);module.gravityY().set(0.0);module.gravityZ.set(0.0);});
 }
 @Override public void close(){ConfigManager.saveState();super.close();}
}
