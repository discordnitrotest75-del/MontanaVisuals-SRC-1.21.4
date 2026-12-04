package dev.montana.gui;

import dev.montana.render.Anim;
import dev.montana.render.Font;
import dev.montana.render.R2D;
import dev.montana.util.Sounds;

/**
 * The Hello intro, a pure function of real time. "Буквы": greetings in several languages type themselves in letter by
 * letter and fly off, then "Hello" is written slowly behind a point of light, pulses and dissolves. "iOS": a cursive
 * "hello" is drawn by a glowing pen in one stroke, like the iPhone welcome screen. Reduced motion: "Hello" fades in and out.
 */
final class HelloIntro {
 private static final String[] WORDS={"Привет","Bonjour","こんにちは","Hola","Hallo"};
 private static final String FINAL="Hello";
 private static final float APPEAR=.45f,SLOT=.5f,STEP=.04f,IN=.24f,LETTER=.12f,LETTER_IN=.42f,HOLD=.75f,DISSOLVE=.6f,SKIP=.35f,DRAW=2.3f;
 private static final int INK=0xfff5f5f7,LIGHT=0xffffff;
 /** Cursive "hello" through these points (x right, y up, baseline 0, ascender ~2.5), joined by a Catmull-Rom spline. */
 private static final float[] PEN={0,.15f,.3f,.55f,.62f,1.25f,.8f,1.9f,.84f,2.3f,.72f,2.48f,.57f,2.25f,.5f,1.6f,.46f,.8f,.42f,0,
  .52f,.5f,.72f,.86f,.95f,.9f,1.07f,.62f,1.07f,.25f,1.15f,.04f,1.35f,.06f,1.62f,.35f,1.8f,.62f,1.78f,.88f,1.6f,.92f,1.46f,.68f,1.47f,.28f,1.62f,.04f,1.88f,.06f,
  2.15f,.45f,2.38f,1.15f,2.52f,1.85f,2.55f,2.32f,2.43f,2.48f,2.3f,2.25f,2.25f,1.5f,2.27f,.6f,2.35f,.12f,2.52f,.03f,
  2.75f,.4f,2.97f,1.15f,3.1f,1.85f,3.13f,2.32f,3.01f,2.48f,2.88f,2.25f,2.83f,1.5f,2.85f,.6f,2.93f,.12f,3.1f,.03f,
  3.35f,.3f,3.55f,.75f,3.72f,.9f,3.9f,.72f,3.9f,.3f,3.72f,.04f,3.52f,.15f,3.5f,.55f,3.68f,.82f,3.95f,.88f,4.2f,.86f,4.4f,.92f};
 private static float[] curve,lengths;
 private final boolean ios,full,sound;private final float speed;private final Font font;
 private long start;private float skippedAt=-1;private int ticked=-1;

 /** full=false is the reduced-motion variant. */
 HelloIntro(boolean ios,Font font,boolean full,boolean sound,float speed){
  this.ios=ios&&full;this.font=font;this.full=full;this.sound=sound;this.speed=Math.max(.2f,speed);
 }
 /** The clock starts on the first frame without the resource-loading overlay, so no part of the intro is hidden behind it. */
 private float now(){
  if(start==0){if(net.minecraft.client.MinecraftClient.getInstance().getOverlay()!=null)return 0;start=System.nanoTime();}
  return (System.nanoTime()-start)/1e9f*speed;
 }
 private float writeStart(){return ios?.35f:full?APPEAR+WORDS.length*SLOT:0;}
 private float writeEnd(){return writeStart()+(ios?DRAW:full?LETTER*(FINAL.length()-1)+LETTER_IN:.5f);}
 private float total(){return writeEnd()+HOLD+DISSOLVE;}
 void skip(){if(skippedAt<0)skippedAt=now();}
 boolean done(){float t=now();return t>=total()||skippedAt>=0&&t-skippedAt>=SKIP;}

 private static float out(float t){return Anim.bezier(.22f,1f,.36f,1f,clamp(t));}
 private static float inOut(float t){return Anim.bezier(.65f,0f,.35f,1f,clamp(t));}
 private static float clamp(float t){return Math.max(0,Math.min(1,t));}

 void draw(float w,float h){
  float t=now(),old=R2D.alpha;
  R2D.alpha=old*(skippedAt<0?1:1-inOut((t-skippedAt)/SKIP));
  float size=Math.min(118,h*.2f),cy=h*.46f;
  if(ios)pen(t,w/2,cy,size);
  else{
   if(full){
    dot(w/2,cy,Math.min(out(t/APPEAR),1-out((t-APPEAR)/.2f)),size);
    for(int i=0;i<WORDS.length;i++)word(i,t-APPEAR-i*SLOT,w/2,cy,size*.78f);
   }
   hello(t,w/2,cy,size);
  }
  R2D.alpha=old;
 }
 /** One passing greeting: letters drop in one by one, the word lifts off and fades while the next one types. */
 private void word(int i,float t,float cx,float cy,float size){
  if(t<0||t>SLOT+.3f)return;
  if(sound&&i>ticked){ticked=i;Sounds.play("ui_slider",1.05f);}
  String s=WORDS[i];float x=cx-font.width(s,size)/2,old=R2D.alpha;
  for(int j=0;j<s.length();j++){
   String c=s.substring(j,j+1);float e=out((t-j*STEP)/IN),gone=inOut((t-SLOT+.12f-j*.018f)/.26f);
   if(e>0&&gone<1){R2D.alpha=old*e*(1-gone);R2D.push();R2D.scaleAt(1.16f-.16f*e,x+font.width(c,size)/2,cy);
    font.drawMidGlow(c,x,cy+9*(1-e)-10*gone,size,INK,.06f+.3f*(1-e));R2D.pop();}
   x+=font.width(c,size);
  }
  R2D.alpha=old;
 }
 /** The final "Hello": slower letters, a light leading the pen, one pulse, then it swells and dissolves into the menu. */
 private void hello(float t,float cx,float cy,float size){
  float ws=writeStart(),we=writeEnd();if(t<ws)return;
  float k=t-we-HOLD,dissolve=k>0?inOut(k/DISSOLVE):0,pulse=t>we?(float)Math.sin(clamp((t-we)/HOLD)*Math.PI):0,old=R2D.alpha;
  float x0=cx-font.width(FINAL,size)/2,x=x0,pen=x0;
  R2D.push();R2D.scaleAt(1+.012f*pulse+.05f*dissolve,cx,cy);
  for(int j=0;j<FINAL.length();j++){
   String c=FINAL.substring(j,j+1);float e=full?out((t-ws-j*LETTER)/LETTER_IN):out((t-ws)/.5f),cw=font.width(c,size);
   if(e>0){R2D.alpha=old*e*(1-dissolve);R2D.push();R2D.scaleAt(1.1f-.1f*e,x+cw/2,cy);
    font.drawMidGlow(c,x,cy+14*(1-e),size,INK,.12f+.14f*pulse+.25f*dissolve+.3f*(1-e));R2D.pop();pen=x+cw*e;}
   x+=cw;
  }
  R2D.pop();R2D.alpha=old;
  if(full&&t<we+.35f)dot(pen,cy,t<we?Math.min(1,(t-ws)/.12f):1-out((t-we)/.35f),size);
 }
 /** iOS variant: the stroke is drawn up to the pen, held, then erased from its start while it glows and fades. */
 private void pen(float t,float cx,float cy,float size){
  float ws=writeStart(),we=writeEnd();if(t<ws)return;
  if(curve==null)build();
  float s=size*.62f,total=lengths[lengths.length-1],x0=cx-2.42f*s,y0=cy+.6f*s;
  float k=t-we-HOLD,dissolve=k>0?inOut(k/DISSOLVE):0,pulse=t>we?(float)Math.sin(clamp((t-we)/HOLD)*Math.PI):0;
  float head=total*inOut((t-ws)/(we-ws)),tail=total*dissolve,width=s*.085f*(1-.5f*dissolve),old=R2D.alpha;
  if(sound&&ticked<0){ticked=0;Sounds.play("ui_slider",1.05f);}
  R2D.push();R2D.scaleAt(1+.012f*pulse+.04f*dissolve,cx,cy);
  float px=0,py=0;
  for(int i=1;i<lengths.length;i++){
   if(lengths[i]<tail)continue;if(lengths[i-1]>head)break;
   float ax=x0+(curve[i*2-2]+curve[i*2-1]*.18f)*s,ay=y0-curve[i*2-1]*s,bx=x0+(curve[i*2]+curve[i*2+1]*.18f)*s,by=y0-curve[i*2+1]*s;
   if(lengths[i]>head){float f=(head-lengths[i-1])/Math.max(1e-4f,lengths[i]-lengths[i-1]);bx=ax+(bx-ax)*f;by=ay+(by-ay)*f;}
   R2D.line(ax,ay,bx,by,width,INK);px=bx;py=by;
  }
  R2D.pop();R2D.alpha=old;
  if(t<we+.35f&&head>0)dot(px,py,t<we?Math.min(1,(t-ws)/.12f):1-out((t-we)/.35f),size);
 }
 /** Samples the spline once: 8 points per span, with running arc length for constant-speed drawing. */
 private static void build(){
  int n=PEN.length/2,steps=8,count=(n-1)*steps+1;float[] c=new float[count*2],l=new float[count];
  for(int i=0;i<n-1;i++)for(int s=0;s<steps;s++){
   float u=s/(float)steps;int a=Math.max(0,i-1),b=i,d=i+1,e=Math.min(n-1,i+2),o=(i*steps+s)*2;
   c[o]=cr(PEN[a*2],PEN[b*2],PEN[d*2],PEN[e*2],u);c[o+1]=cr(PEN[a*2+1],PEN[b*2+1],PEN[d*2+1],PEN[e*2+1],u);
  }
  c[count*2-2]=PEN[n*2-2];c[count*2-1]=PEN[n*2-1];
  for(int i=1;i<count;i++)l[i]=l[i-1]+(float)Math.hypot(c[i*2]-c[i*2-2],c[i*2+1]-c[i*2-1]);
  curve=c;lengths=l;
 }
 private static float cr(float p0,float p1,float p2,float p3,float t){float t2=t*t,t3=t2*t;return .5f*(2*p1+(p2-p0)*t+(2*p0-5*p1+4*p2-p3)*t2+(3*p1-p0-3*p2+p3)*t3);}
 private static void dot(float x,float y,float a,float size){
  if(a<=.01f)return;float old=R2D.alpha;R2D.alpha=old*a;
  float r=Math.max(3f,size*.045f);
  R2D.glowCircle(x,y,r,r*6,0x80000000|LIGHT);
  R2D.circle(x,y,r,0xff000000|LIGHT);
  R2D.alpha=old;
 }
}
