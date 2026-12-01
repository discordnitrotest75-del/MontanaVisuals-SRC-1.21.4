package dev.montana.gui;

import dev.montana.render.*;

/** Flat dark surfaces of the welcome screens: translucent graphite, hairline edge, soft white glow on hover, press flash. No blur. */
final class MenuSurface {
 static final int FILL=0x9e0b0c10,EDGE=0x1affffff;
 private float hover,press;

 static void panel(float x,float y,float w,float h,float r,float glow){
  var t=dev.montana.modules.ThemeModule.I;if(t!=null)glow=t.hoverGlow.on()?Math.min(2,glow*t.glowStrength.f()):0;
  if(glow>.01f)R2D.shadow(x,y,w,h,r,18,Colors.withAlphaF(0xffffff,Math.min(.5f,.24f*glow)));
  R2D.rect(x,y,w,h,r,FILL);
  R2D.rect(x,y,w,h,r,Colors.withAlphaF(0xffffff,Math.min(.14f,.07f*glow)));
  R2D.outline(x,y,w,h,r,1,Colors.withAlphaF(0xffffff,Math.min(.5f,.10f+.22f*glow)));
 }

 /** Draws a button and returns whether the mouse is over it. hover ~170 ms, press flash ~200 ms, disabled = dimmed, no glow. */
 boolean draw(float x,float y,float w,float h,float r,float mx,float my,boolean disabled){
  boolean in=!disabled&&mx>=x&&my>=y&&mx<x+w&&my<y+h;
  hover=Anim.to(hover,in?1:0,14);press=Anim.to(press,0,9);
  float s=1+.03f*hover-.03f*press;
  R2D.push();R2D.scaleAt(s,x+w/2,y+h/2);
  float old=R2D.alpha;if(disabled)R2D.alpha=old*.45f;
  panel(x,y,w,h,r,hover);
  if(press>.01f)R2D.rect(x,y,w,h,r,Colors.withAlphaF(0xffffff,.18f*press));
  R2D.alpha=old;R2D.pop();
  return in;
 }
 float hover(){return hover;}
 void pressed(){press=1;}
}
