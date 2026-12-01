package dev.montana.gui;

import dev.montana.render.Anim;
import dev.montana.render.Font;
import dev.montana.render.R2D;
import dev.montana.util.Sounds;

/**
 * Apple-style "Hello": a point of light appears, greetings in other languages cross-fade quickly, then the light writes
 * the greeting of the menu language letter by letter, it pulses once and dissolves. Pure function of real time.
 */
final class HelloIntro {
 private static final String[] ALL={"こんにちは","Bonjour","Hola","Привет","Hello"};
 private static final float APPEAR=.5f,SLOT=.3f,FADE=.12f,LETTER=.17f,HOLD=.7f,DISSOLVE=.6f,SKIP=.35f;
 private static final int INK=0xfff3f5fa,LIGHT=0xdfe9ff;
 private final String word;private final String[] flashes;private final boolean full,sound;private final float speed;
 private long start;private float skippedAt=-1;private int ticked=-1;

 /** full=false is the reduced-motion variant: the word only fades in and out. */
 HelloIntro(String word,boolean full,boolean sound,float speed){
  this.word=word;this.full=full;this.sound=sound;this.speed=Math.max(.2f,speed);
  int n=0;String[] other=new String[ALL.length];for(String s:ALL)if(!s.equals(word))other[n++]=s;
  flashes=full?java.util.Arrays.copyOf(other,Math.min(4,n)):new String[0];
 }
 /** The clock starts on the first frame without the resource-loading overlay, so no part of the intro is hidden behind it. */
 private float now(){
  if(start==0){if(net.minecraft.client.MinecraftClient.getInstance().getOverlay()!=null)return 0;start=System.nanoTime();}
  return (System.nanoTime()-start)/1e9f*speed;
 }
 private float writeStart(){return full?APPEAR+flashes.length*SLOT:0;}
 private float writeEnd(){return writeStart()+(full?LETTER*word.length():.4f);}
 private float total(){return writeEnd()+HOLD+DISSOLVE;}
 void skip(){if(skippedAt<0)skippedAt=now();}
 boolean done(){float t=now();return t>=total()||skippedAt>=0&&t-skippedAt>=SKIP;}

 private static float out(float t){return Anim.bezier(.22f,1f,.36f,1f,t);}
 private static float inOut(float t){return Anim.bezier(.65f,0f,.35f,1f,t);}

 void draw(float w,float h){
  float t=now(),old=R2D.alpha;
  float master=skippedAt<0?1:1-inOut((t-skippedAt)/SKIP);
  float size=Math.min(118,h*.2f),cy=h*.46f;
  for(int i=0;i<flashes.length;i++){
   float s=APPEAR+i*SLOT-FADE/2,e=s+SLOT+FADE;if(t<s||t>e)continue;
   if(sound&&i>ticked&&t>=s+FADE/2){ticked=i;Sounds.play("ui_slider",1.05f);}
   float a=Math.min(out((t-s)/FADE),out((e-t)/FADE));
   R2D.alpha=old*master*a;R2D.push();R2D.scaleAt(.96f+.04f*out((t-s)/(SLOT+FADE)),w/2,cy);
   Font.MEDIUM.drawMidGlow(flashes[i],w/2-Font.MEDIUM.width(flashes[i],size)/2,cy-4*out((t-s)/(SLOT+FADE)),size,INK,.1f);
   R2D.pop();
  }
  float ws=writeStart(),we=writeEnd(),x0=w/2-Font.MEDIUM.width(word,size)/2;
  if(full&&t<ws+.15f)dot(w/2,cy,master*Math.min(out(t/APPEAR),1-out((t-APPEAR)/.2f)),size);
  if(t>=ws){
   float k=t-we-HOLD,dissolve=k>0?inOut(k/DISSOLVE):0,pulse=t>we?(float)Math.sin(Math.min(1,(t-we)/HOLD)*Math.PI):0;
   float a=full?1:out((t-ws)/(we-ws));
   R2D.alpha=old*master*a*(1-dissolve);R2D.push();R2D.scaleAt(1+.012f*pulse+.05f*dissolve,w/2,cy);
   if(full&&t<we){
    float pos=(t-ws)/LETTER;int n=Math.min(word.length()-1,(int)pos);float f=inOut(Math.min(1,pos-n));
    float pen=x0+Font.MEDIUM.width(word.substring(0,n),size)+Font.MEDIUM.width(word.substring(n,n+1),size)*f;
    R2D.pushScissor(x0-size,cy-size,pen-x0+size,size*2);
    Font.MEDIUM.drawMidGlow(word,x0,cy,size,INK,.12f);
    R2D.popScissor();
    float cap=Font.MEDIUM.capHeight(size);
    dot(pen,cy+(float)Math.sin(f*Math.PI*2)*cap*.32f,master*Math.min(1,(t-ws)/.12f),size);
   }else Font.MEDIUM.drawMidGlow(word,x0,cy,size,INK,.12f+.14f*pulse+.25f*dissolve);
   R2D.pop();
   if(full&&t>=we&&t<we+.35f)dot(x0+Font.MEDIUM.width(word,size),cy,master*(1-out((t-we)/.35f)),size);
  }
  R2D.alpha=old;
 }
 private static void dot(float x,float y,float a,float size){
  if(a<=.01f)return;float old=R2D.alpha;R2D.alpha=old*a;
  float r=Math.max(3f,size*.045f);
  R2D.glowCircle(x,y,r,r*6,0x80000000|LIGHT);
  R2D.circle(x,y,r,0xff000000|LIGHT);
  R2D.alpha=old;
 }
}
