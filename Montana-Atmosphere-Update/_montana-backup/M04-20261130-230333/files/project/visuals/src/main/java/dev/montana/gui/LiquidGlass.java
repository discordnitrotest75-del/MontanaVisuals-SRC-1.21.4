package dev.montana.gui;

import dev.montana.modules.ThemeModule;
import dev.montana.render.*;

/** Liquid Glass capsules for the welcome screens: blurred backdrop, refraction rim, faint chromatic edge, hover/press states. */
final class LiquidGlass {
 private float hover,press;

 /** Static glass panel (no interaction state). */
 static void panel(float x,float y,float w,float h,float r,float strength){
  if(ThemeModule.I!=null&&ThemeModule.I.needsHudBlur()){Blur.capture();R2D.glass(x,y,w,h,r,Colors.withAlphaF(0xffffff,.16f+.10f*strength),5,.34f+.2f*strength);}
  else R2D.rect(x,y,w,h,r,Colors.withAlphaF(0x1a1d24,.82f));
  R2D.outline(x-.6f,y,w,h,r,1,Colors.withAlphaF(0xff7a8a,.07f*strength));
  R2D.outline(x+.6f,y,w,h,r,1,Colors.withAlphaF(0x7aa8ff,.07f*strength));
  R2D.outlineV(x,y,w,h,r,1,Colors.withAlphaF(0xffffff,.30f+.20f*strength),Colors.withAlphaF(0xffffff,.08f+.08f*strength));
 }

 /** Draws a glass button and returns whether the mouse is over it. hover ~170 ms, press flash ~200 ms, disabled = no glow. */
 boolean draw(float x,float y,float w,float h,float r,float mx,float my,boolean disabled){
  boolean in=!disabled&&mx>=x&&my>=y&&mx<x+w&&my<y+h;
  hover=Anim.to(hover,in?1:0,14);press=Anim.to(press,0,9);
  float s=1+.04f*hover-.03f*press,cx=x+w/2,cy=y+h/2;
  R2D.push();R2D.scaleAt(s,cx,cy);
  float old=R2D.alpha;if(disabled)R2D.alpha=old*.45f;
  if(hover>.01f)R2D.shadow(x,y,w,h,r,10,Colors.withAlphaF(0xbcd2ff,.10f*hover));
  panel(x,y,w,h,r,disabled?0:hover);
  if(press>.01f)R2D.rect(x,y,w,h,r,Colors.withAlphaF(0xffffff,.22f*press));
  R2D.alpha=old;R2D.pop();
  return in;
 }
 void pressed(){press=1;}
}
