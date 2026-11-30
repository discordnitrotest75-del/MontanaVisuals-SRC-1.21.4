package dev.montana.fx;
/** Allocation-free, dependency-free budgets and smooth motion shared by the effects. */
public final class AtmosphereMath {
 public static float clamp(float x,float a,float b){return !Float.isFinite(x)?a:Math.max(a,Math.min(b,x));}
 public static float smooth(float a,float b,float x){float t=clamp((x-a)/Math.max(.00001f,b-a),0,1);return t*t*(3-2*t);}
 public static int target(double density,double radius,float quality,boolean storm){
  if(!Double.isFinite(density)||!Double.isFinite(radius))return 0;
  return (int)Math.max(0,Math.min(1536,Math.round(Math.max(0,density)*Math.max(0,radius)*.32*clamp(quality,0,1)*(storm?1.25:1))));
 }
 public static float gust(double seconds,float strength){if(!Double.isFinite(seconds))return 1;return 1+clamp(strength,0,1)*(.32f*(float)Math.sin(seconds*.47)+.15f*(float)Math.sin(seconds*1.13+.7));}
 public static int columnSlot(int x,int z){int h=x*73428767^z*912931;h^=h>>>16;return h&2047;}
 public static float random(int i,int salt){int h=i*374761393+salt*668265263;h=(h^(h>>>13))*1274126177;return ((h^(h>>>16))&0xffffff)/(float)0xffffff;}
 public static float lensX(int i){return .25f+random(i,17)*.62f;}
 public static float lensY(int i){return .14f+random(i,31)*.65f;}
 private AtmosphereMath(){}
}
