package dev.montana.hud;

import dev.montana.render.*;

/**
 * Dynamic Island shared by the menu and the in-game HUD (layout after Arcanic Visuals, restyled for Montana): a flat,
 * partly see-through graphite plate with small corners and two satellites (left: clock, right: status) that bud off and melt back, spring-driven size, a cross-fade
 * between views, white glow on hover and a pulse with comets running round the edge on events. Callers fill
 * {@link #view}, {@link #left} and {@link #right} every frame and call {@link #draw}.
 */
public final class Island {
 public static final int IDLE=0,TOGGLE=1,NOTE=2,MUSIC=3,INFO=4;
 private static final int WHITE=0xffffffff,SOFT=0xffb4b4bc,GREY=0xff8e8e98;
 /** Corner radius of the island and its satellites: small corners like Arcanic's plates, not a full capsule. */
 static final float RADIUS=8;

 /** Damped spring; the first step snaps to the target. */
 public static final class Spring{
  public float v,vel;private boolean set;
  public float step(float target,float dt,float k,float d){
   if(!set){v=target;set=true;return v;}
   float h=dt/4;for(int i=0;i<4;i++){vel+=(k*(target-v)-d*vel)*h;v+=vel*h;}return v;
  }
 }
 /** What the island shows; key() decides when the content cross-fades. */
 public static final class View{
  public int kind;public String title="",sub="";public boolean on;public float progress=-1;
  String key(){return kind+"|"+title+"|"+(kind==MUSIC||kind==INFO?sub:"");}
  void copy(View o){kind=o.kind;title=o.title;sub=o.sub;on=o.on;progress=o.progress;}
 }

 public final View view=new View();
 public String left="",right="",rightIcon;
 /** Glow multiplier and whether hovering lights the island (Theme settings). */
 public float glowMul=1;public boolean hoverGlow=true;
 /** Main capsule bounds after the last draw, for hit tests. */
 public float x,y,w,h;public boolean over;
 private final View shown=new View(),leaving=new View();
 private final Spring mw=new Spring(),mh=new Spring(),mr=new Spring(),lo=new Spring(),ro=new Spring(),hover=new Spring(),knob=new Spring(),frame=new Spring();
 private final IslandShape.Spec spec=new IslandShape.Spec();
 private long since=System.nanoTime()-1_000_000_000L,last;private boolean first=true;

 public boolean contains(float px,float py){return px>=x&&py>=y&&px<x+w&&py<y+h;}
 /** Total width including satellites, for HUD placement. */
 public float frameWidth(){return frame.v;}

 public void draw(float cx,float top,float mx,float my){
  long now=System.nanoTime();float dt=last==0?1/60f:Math.min(.05f,(now-last)/1e9f);last=now;
  if(first||!view.key().equals(shown.key())){
   leaving.copy(first?view:shown);shown.copy(view);if(!first)since=now;first=false;
   if(view.kind==TOGGLE)knob.v=view.on?0:1;
  }else shown.copy(view);
  float age=(now-since)/1e9f;
  over=contains(mx,my);
  float hv=hover.step(over?1:0,dt,260,26);
  float[] size=size(shown);
  float W=mw.step(size[0]+4*hv,dt,240,26),H=mh.step(size[1]+hv,dt,240,26),R=mr.step(Math.min(size[1]/2,RADIUS),dt,240,31);
  W=Math.max(0,W);H=Math.max(0,H);
  boolean sats=shown.kind==IDLE||shown.kind==MUSIC,late=age>.15f;
  float lW0=left.isEmpty()?0:Font.SEMIBOLD.width(left,11.5f)+20,rW0=right.isEmpty()?0:Font.MEDIUM.width(right,11)+20+(rightIcon==null?0:14);
  if(lW0>0&&rW0>0)lW0=rW0=Math.max(lW0,rW0);
  float l=lo.step(sats&&late&&lW0>0?1:0,dt,200,24),r=ro.step(sats&&late&&rW0>0?1:0,dt,200,24);
  float lk=clamp(l),rk=clamp(r),gap=6,satH=22,cy=top+H/2,mainL=cx-W/2,mainR=cx+W/2;
  float lW=lW0*(.3f+.7f*lk),rW=rW0*(.3f+.7f*rk);
  float lCx=mainL+lW/2+(mainL-gap-lW0/2-(mainL+lW/2))*l,rCx=mainR-rW/2+(mainR+gap+rW0/2-(mainR-rW/2))*r;
  frame.step(W+2*(gap+Math.max(lW0,rW0)),dt,300,35);
  x=mainL;y=top;w=W;h=H;
  var s=spec;
  s.mx=cx;s.my=cy;s.mw=W/2;s.mh=H/2;s.mr=R;
  s.lx=lCx;s.ly=cy;s.lw=lk>.02f?lW/2:0;s.lh=satH*(.45f+.55f*lk)/2;
  s.rx=rCx;s.ry=cy;s.rw=rk>.02f?rW/2:0;s.rh=satH*(.45f+.55f*rk)/2;
  s.melt=10+14*Math.max(4*lk*(1-lk),4*rk*(1-rk));
  boolean event=shown.kind==TOGGLE||shown.kind==NOTE;
  float pulse=event&&age<3?(float)Math.exp(-age*2.3f):0;
  s.glowColor=shown.kind==TOGGLE&&!shown.on?0xa0a0a8:0xffffff;
  s.glow=glowMul*Math.max(hoverGlow?.32f*hv:0,.45f*pulse);
  s.sweep=glowMul*(event?pulse:0);s.sweepHead=.25f+age/.9f;
  IslandShape.draw(s);
  float in=smooth(.06f,.24f,age),out=1-smooth(0,.14f,age),old=R2D.alpha;
  R2D.pushScissor(mainL,top,W,H);
  if(out>.01f&&!leaving.key().equals(shown.key())){R2D.alpha=old*out;content(leaving,cx,cy,W,H,dt);}
  R2D.alpha=old*(leaving.key().equals(shown.key())?1:in);content(shown,cx,cy,W,H,dt);
  R2D.popScissor();
  if(lk>.02f){R2D.alpha=old*smooth(.55f,1,lk);R2D.pushScissor(lCx-lW/2,cy-satH/2,lW,satH);Font.SEMIBOLD.drawMidCentered(left,lCx,cy,11.5f,WHITE);R2D.popScissor();}
  if(rk>.02f){R2D.alpha=old*smooth(.55f,1,rk);R2D.pushScissor(rCx-rW/2,cy-satH/2,rW,satH);
   float tw=Font.MEDIUM.width(right,11)+(rightIcon==null?0:14),tx=rCx-tw/2;
   if(rightIcon!=null){Icons.draw(rightIcon,tx+5,cy,10.5f,0xe6ffffff);tx+=14;}
   Font.MEDIUM.drawMid(right,tx,cy,11,0xe6ffffff);R2D.popScissor();}
  R2D.alpha=old;
 }

 /** Target width / height of the island for a view. */
 private static float[] size(View v){
  return switch(v.kind){
   case TOGGLE->new float[]{Math.max(190,Math.max(Font.SEMIBOLD.width(v.title,12),Font.MEDIUM.width(v.sub,10))+86),42};
   case NOTE->new float[]{Math.min(380,Font.MEDIUM.width(v.title,11.5f)+44),30};
   case MUSIC->new float[]{Math.max(220,Math.min(340,Math.max(Font.SEMIBOLD.width(v.title,12),Font.MEDIUM.width(v.sub,10))+76)),46};
   case INFO->new float[]{Math.min(520,Math.max(Font.SEMIBOLD.width(v.title,12),Font.MEDIUM.width(v.sub,11))+48),54};
   default->new float[]{idleWidth(v),30};
  };
 }
 private static float idleWidth(View v){return 24+11+8+Font.SEMIBOLD.width(v.title,12)+(v.sub.isEmpty()?0:17+Math.min(170,Font.MEDIUM.width(v.sub,11.5f)));}

 private void content(View v,float cx,float cy,float W,float H,float dt){
  float x=cx-W/2;
  switch(v.kind){
   case TOGGLE->{
    float k=knob.step(v.on?1:0,dt,300,26);
    Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(v.title,12,W-90),x+16,cy-6.5f,12,WHITE);
    Font.MEDIUM.drawMid(v.sub,x+16,cy+7.5f,10,GREY);
    float sx=x+W-16-28,sy=cy-8;
    R2D.rect(sx,sy,28,16,8,Colors.lerp(0xff3a3a40,0xffffffff,clamp(k)));
    R2D.circle(sx+8+12*k,cy,6,Colors.lerp(0xffd8d8dc,0xff000000,clamp(k)));
   }
   case NOTE->{R2D.circle(x+15,cy,3,WHITE);Font.MEDIUM.drawMid(Font.MEDIUM.trim(v.title,11.5f,W-40),x+25,cy,11.5f,0xffececf0);}
   case MUSIC->{
    float t=(System.nanoTime()%10_000_000_000L)/1e9f;
    for(int i=0;i<4;i++){float bar=4+(float)(Math.sin(t*(4.1+i*.45)+i*1.7)*.5+.5)*12;R2D.rect(x+14+i*4.5f,cy-bar/2,2.5f,bar,1.2f,WHITE);}
    Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(v.title,12,W-56),x+40,cy-8,12,WHITE);
    Font.MEDIUM.drawMid(Font.MEDIUM.trim(v.sub,10,W-56),x+40,cy+5,10,SOFT);
    if(v.progress>=0){float bw=W-56;R2D.rect(x+40,cy+14,bw,2,1,0x40ffffff);R2D.rect(x+40,cy+14,bw*clamp(v.progress),2,1,WHITE);}
   }
   case INFO->{
    Font.SEMIBOLD.drawMidCentered(Font.SEMIBOLD.trim(v.title,12,W-28),cx,cy-8,12,WHITE);
    Font.MEDIUM.drawMidCentered(Font.MEDIUM.trim(v.sub,11,W-28),cx,cy+9,11,SOFT);
   }
   default->{
    float px=cx-idleWidth(v)/2+12;
    float breathe=(float)Math.sin(Math.PI*((System.currentTimeMillis()%4200L)/4200f));
    PixelLogo.draw(px,cy-5.5f,11,WHITE,.7f+.6f*breathe*breathe);px+=19;
    px+=Font.SEMIBOLD.drawMid(v.title,px,cy,12,WHITE);
    if(!v.sub.isEmpty()){R2D.circle(px+8.5f,cy,1.3f,0x48ffffff);Font.MEDIUM.drawMid(Font.MEDIUM.trim(v.sub,11.5f,170),px+17,cy,11.5f,SOFT);}
   }
  }
 }
 private static float clamp(float v){return Math.max(0,Math.min(1,v));}
 private static float smooth(float a,float b,float t){float x=clamp((t-a)/(b-a));return x*x*(3-2*x);}
}
