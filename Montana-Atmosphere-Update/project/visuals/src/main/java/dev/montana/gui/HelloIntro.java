package dev.montana.gui;

import dev.montana.render.Anim;
import dev.montana.render.Font;
import dev.montana.render.R2D;
import dev.montana.util.Sounds;

/**
 * The Hello intro after Apple's welcome screen, a pure function of real time: a handwritten "hello" (Pacifico) is
 * written from left to right as if by a pen. The written part is revealed behind a soft edge, so the stroke grows
 * instead of popping in; it then holds with a faint glow and dissolves into the menu. Eleven clipped text draws per frame
 * (one solid part and ten edge slices of five glyphs), nothing is allocated while it runs. Reduced motion: the word fades in and out.
 */
final class HelloIntro {
 private static final String WORD="hello";
 private static final float START=.35f,WRITE=2.6f,HOLD=.9f,DISSOLVE=.7f,SKIP=.35f;
 private static final int INK=0xfff5f5f7;
 /** Width of the soft leading edge in em; split into this many fading slices. */
 private static final float EDGE=.22f;private static final int SLICES=10;
 private final boolean full,sound;private final float speed;private final Font font=Font.PACIFICO;
 private long start;private float skippedAt=-1;private boolean ticked;

 /** full=false is the reduced-motion variant. */
 HelloIntro(boolean full,boolean sound,float speed){this.full=full;this.sound=sound;this.speed=Math.max(.2f,speed);}
 /** The clock starts on the first frame without the resource-loading overlay, so no part of the intro is hidden behind it. */
 private float now(){
  if(start==0){if(net.minecraft.client.MinecraftClient.getInstance().getOverlay()!=null)return 0;start=System.nanoTime();}
  return (System.nanoTime()-start)/1e9f*speed;
 }
 private float writeEnd(){return START+(full?WRITE:.6f);}
 private float total(){return writeEnd()+HOLD+DISSOLVE;}
 void skip(){if(skippedAt<0)skippedAt=now();}
 boolean done(){float t=now();return t>=total()||skippedAt>=0&&t-skippedAt>=SKIP;}

 private static float clamp(float t){return Math.max(0,Math.min(1,t));}
 private static float inOut(float t){return Anim.bezier(.65f,0f,.35f,1f,clamp(t));}
 /** Pen speed: a calm start, an even middle, a gentle landing (Apple's welcome stroke). */
 private static float pen(float t){return Anim.bezier(.42f,.05f,.38f,1f,clamp(t));}

 void draw(float w,float h){
  float t=now();if(t<START)return;
  float old=R2D.alpha;
  R2D.alpha=old*(skippedAt<0?1:1-inOut((t-skippedAt)/SKIP));
  float size=Math.min(150,h*.24f),cx=w/2,cy=h*.46f;
  float tw=font.width(WORD,size),x0=cx-tw/2;
  float we=writeEnd(),k=t-we-HOLD,dissolve=k>0?inOut(k/DISSOLVE):0;
  float pulse=t>we?(float)Math.sin(clamp((t-we)/HOLD)*Math.PI):0;
  float glow=.10f+.10f*pulse+.22f*dissolve;
  if(sound&&!ticked){ticked=true;Sounds.play("ui_slider",1.05f);}
  R2D.push();R2D.scaleAt(1+.012f*pulse+.045f*dissolve,cx,cy);
  R2D.alpha*=1-dissolve;
  if(!full){R2D.alpha*=inOut((t-START)/.6f);font.drawMidGlow(WORD,x0,cy,size,INK,glow);}
  else{
   float edge=EDGE*size,pad=size*.6f,top=cy-size*1.2f,bottom=size*2.4f;
   // the head runs a little past both ends so the first and last strokes are written in full
   float head=x0-edge+(tw+edge*2)*pen((t-START)/WRITE);
   float solid=head-edge;
   if(solid>x0-pad){R2D.pushScissor(x0-pad,top,solid-(x0-pad),bottom);font.drawMidGlow(WORD,x0,cy,size,INK,glow);R2D.popScissor();}
   float a=R2D.alpha,sw=edge/SLICES;
   for(int i=0;i<SLICES;i++){
    float sx=solid+i*sw;if(sx+sw<=x0-pad)continue;
    R2D.alpha=a*(1-(i+.5f)/SLICES);
    R2D.pushScissor(sx,top,sw,bottom);font.drawMidGlow(WORD,x0,cy,size,INK,glow);R2D.popScissor();
   }
   R2D.alpha=a;
  }
  R2D.pop();
  R2D.alpha=old;
 }
}
