package dev.montana.hud;
import dev.montana.core.Category;
import dev.montana.core.Module;
import dev.montana.render.R2D;
public abstract class HudModule extends Module {
 public float fx,fy,scale=1,w=160,h=36;
 protected HudModule(String n,String d,String icon,float x,float y){super(n,d,Category.HUD,icon);fx=x;fy=y;}
 public void renderAt(boolean editor){if(dev.montana.modules.StreamerMode.hideWidget(name))return;float x=fx*R2D.width(),y=fy*R2D.height();R2D.push();try{R2D.translate(x,y);R2D.scale(scale);draw();if(editor)R2D.outline(0,0,w,h,8,1,0xff4bb9ff);}finally{R2D.pop();}}
 protected abstract void draw();
}
