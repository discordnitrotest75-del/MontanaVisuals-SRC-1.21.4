package dev.montana.knife;
/** Original, interpolated animation curves. Angles are radians and translations use model-space units. */
public final class KnifeMotion {
 private KnifeMotion(){}
 public record Pose(float x,float y,float z,float rx,float ry,float rz,float left,float right){}
 // Time, position XYZ, rotation XYZ, butterfly hinge angles (open = 0).
 private static final float[][][] DRAW={
  {{0,.10f,-.18f,.05f,.4f,-.3f,-3.4f,0,0},{.35f,.02f,-.02f,0,.15f,.15f,-1.8f,0,0},{.72f,-.015f,.025f,0,-.1f,.08f,.15f,0,0},{1,0,0,0,0,0,0,0,0}},
  {{0,.08f,-.16f,.05f,.3f,-.5f,-.6f,3.14f,3.14f},{.23f,.02f,-.07f,0,-.35f,.45f,-.8f,2.9f,1.1f},{.48f,-.03f,.03f,0,.1f,.5f,.55f,.15f,2.5f},{.73f,.01f,.01f,0,.08f,-.18f,.13f,0,.25f},{1,0,0,0,0,0,0,0,0}},
  {{0,.06f,-.25f,.12f,-.9f,-.18f,.12f,0,0},{.35f,0,.015f,-.04f,.25f,.1f,-.1f,0,0},{.65f,0,-.01f,0,-.07f,0,.025f,0,0},{1,0,0,0,0,0,0,0,0}},
  {{0,.08f,-.18f,.08f,-.5f,.4f,.7f,0,0},{.43f,-.02f,.02f,-.02f,.15f,-.15f,-.18f,0,0},{.72f,.005f,-.01f,0,-.04f,.03f,.04f,0,0},{1,0,0,0,0,0,0,0,0}},
  {{0,.06f,-.2f,.08f,.2f,-1.0f,-.2f,0,0},{.38f,0,.015f,-.025f,-.15f,.35f,.05f,0,0},{.7f,0,-.01f,0,.03f,-.08f,0,0,0},{1,0,0,0,0,0,0,0,0}}
 };
 private static final float[][][] INSPECT={
  {{0,0,0,0,0,0,0,0,0},{.24f,-.08f,.08f,-.05f,.35f,.4f,-1.1f,0,0},{.52f,-.03f,.09f,-.03f,.45f,.12f,-3.2f,0,0},{.78f,.01f,.025f,0,.10f,0,-5.6f,0,0},{1,0,0,0,0,0,-6.283185f,0,0}},
  {{0,0,0,0,0,0,0,0,0},{.18f,-.04f,.08f,-.04f,.2f,.5f,-.45f,2.8f,.2f},{.38f,-.08f,.11f,-.04f,-.45f,.75f,.55f,1.1f,2.8f},{.58f,-.05f,.12f,-.05f,.30f,-.25f,1.0f,2.6f,.45f},{.78f,.01f,.04f,0,-.1f,.25f,.2f,.2f,2.0f},{1,0,0,0,0,0,0,0,0}},
  {{0,0,0,0,0,0,0,0,0},{.22f,-.10f,.09f,-.04f,.15f,.7f,-.18f,0,0},{.42f,-.12f,.1f,-.04f,.2f,1.15f,-.25f,0,0},{.68f,-.12f,.1f,-.04f,.2f,1.15f,-.25f,0,0},{.86f,-.03f,.02f,0,.05f,.2f,-.05f,0,0},{1,0,0,0,0,0,0,0,0}},
  {{0,0,0,0,0,0,0,0,0},{.25f,-.08f,.09f,-.03f,.3f,.75f,.25f,0,0},{.49f,-.11f,.1f,-.04f,.25f,1.0f,.35f,0,0},{.7f,-.11f,.1f,-.04f,.25f,1.0f,.35f,0,0},{1,0,0,0,0,0,0,0,0}},
  {{0,0,0,0,0,0,0,0,0},{.25f,-.05f,.06f,-.02f,-.2f,-.8f,.15f,0,0},{.48f,-.06f,.09f,-.04f,.35f,-1.15f,.3f,0,0},{.72f,-.06f,.09f,-.04f,.35f,-1.15f,.3f,0,0},{1,0,0,0,0,0,0,0,0}}
 };
 private static final float[][] SLASH={{0,0,0,0,0,0,0,0,0},{.18f,.11f,-.04f,.06f,.18f,-.42f,-.25f,0,0},{.43f,-.20f,-.08f,-.16f,-.7f,.7f,.52f,0,0},{.7f,-.08f,-.03f,-.08f,-.22f,.25f,.14f,0,0},{1,0,0,0,0,0,0,0,0}};
 private static final float[][] STAB={{0,0,0,0,0,0,0,0,0},{.22f,.04f,-.06f,.12f,.22f,-.14f,.1f,0,0},{.42f,-.08f,.03f,-.31f,-.75f,.20f,-.15f,0,0},{.62f,-.06f,.01f,-.20f,-.42f,.12f,-.08f,0,0},{1,0,0,0,0,0,0,0,0}};
 // Monotone Hermite interpolation retains velocity between keys and avoids overshoot.
 private static float tangent(float[][] k,int i,int column){
  if(i<=0||i>=k.length-1)return 0;
  float a=(k[i][column]-k[i-1][column])/(k[i][0]-k[i-1][0]);
  float b=(k[i+1][column]-k[i][column])/(k[i+1][0]-k[i][0]);
  if(a*b<=0)return 0;
  return 2*a*b/(a+b);
 }
 private static float value(float[][] k,int i,int column,float q,float q2,float q3,float d){
  float[] a=k[i],b=k[i+1];return (2*q3-3*q2+1)*a[column]+(q3-2*q2+q)*d*tangent(k,i,column)+(-2*q3+3*q2)*b[column]+(q3-q2)*d*tangent(k,i+1,column);
 }
 private static Pose interpolate(float[][] k,float t){
  t=Float.isFinite(t)?Math.max(0,Math.min(1,t)):0;int i=0;while(i<k.length-2&&t>k[i+1][0])i++;
  float d=k[i+1][0]-k[i][0],q=(t-k[i][0])/d,q2=q*q,q3=q2*q;
  return new Pose(value(k,i,1,q,q2,q3,d),value(k,i,2,q,q2,q3,d),value(k,i,3,q,q2,q3,d),value(k,i,4,q,q2,q3,d),value(k,i,5,q,q2,q3,d),value(k,i,6,q,q2,q3,d),value(k,i,7,q,q2,q3,d),value(k,i,8,q,q2,q3,d));
 }
 /** Frame-rate-independent clock. Re-entering the menu never accumulates a time step. */
 public static float progress(long now,long start,float seconds){
  if(start==0)return 1;
  if(!Float.isFinite(seconds)||seconds<=0)return 1;
  double elapsed=(double)now-(double)start;
  return (float)Math.max(0,Math.min(1,elapsed/(seconds*1e9)));
 }
 public static float speed(float s){return Float.isFinite(s)?Math.max(.4f,Math.min(2,s)):1;}
 private static float mix(float a,float b,float t){return a+(b-a)*t;}
 private static float angle(float a,float b,float t){float delta=(float)Math.atan2(Math.sin(b-a),Math.cos(b-a));return a+delta*t;}
 public static Pose blend(Pose a,Pose b,float t){t=Float.isFinite(t)?Math.max(0,Math.min(1,t)):0;t=t*t*(3-2*t);return new Pose(mix(a.x,b.x,t),mix(a.y,b.y,t),mix(a.z,b.z,t),angle(a.rx,b.rx,t),angle(a.ry,b.ry,t),angle(a.rz,b.rz,t),angle(a.left,b.left,t),angle(a.right,b.right,t));}
 public static Pose draw(int type,float p){return interpolate(DRAW[Math.max(0,Math.min(4,type))],p);}
 public static Pose inspect(int type,float p){return interpolate(INSPECT[Math.max(0,Math.min(4,type))],p);}
 public static Pose attack(int type,float p,boolean alternate){
  p=Float.isFinite(p)?Math.max(0,Math.min(1,p)):0;Pose v=interpolate(alternate?STAB:SLASH,p);float ax=v.x(),ay=v.y(),az=v.z(),arx=v.rx(),ary=v.ry(),arz=v.rz(),al=v.left(),ar=v.right();float arc=(float)Math.sin(Math.PI*Math.max(0,Math.min(1,p)));
  switch(type){
   case 0 -> {arz*=-1.15f;ary*=.8f;arx-=.12f*arc;} // reverse grip
   case 1 -> {ary*=1.25f;arz*=1.2f;al=.16f*arc;ar=-.10f*arc;} // small handle follow-through
   case 2 -> {az*=1.2f;arx*=1.08f;} // heavier bayonet
   case 3 -> {ax*=1.12f;arz*=1.16f;}
   case 4 -> {ary*=-1;az*=1.15f;}
  }
  return new Pose(ax,ay,az,arx,ary,arz,al,ar);
 }
}
