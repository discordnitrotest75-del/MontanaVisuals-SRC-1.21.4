package dev.montana.fx;
/** Deterministic guards shared by the live renderer and dependency-free regression tests. */
public final class RenderSafety {
 private RenderSafety(){}
 public static float bounded(float value,float fallback,float min,float max){return Float.isFinite(value)?Math.max(min,Math.min(max,value)):fallback;}
 public static float delta(float seconds){return Float.isFinite(seconds)?Math.max(0,Math.min(.1f,seconds)):0;}
 public static float follow(float current,float target,float speed,float multiplier,float seconds){
  if(!Float.isFinite(target))return Float.isFinite(current)?current:0;
  if(!Float.isFinite(current))return target;
  if(!Float.isFinite(speed)||speed<=0)return current;
  float m=Float.isFinite(multiplier)?Math.max(0,Math.min(8,multiplier)):1;
  float k=-(float)Math.expm1(-speed*m*delta(seconds)),value=(float)((double)current+((double)target-current)*k);
  return Math.abs(target-value)<.0005f?target:value;
 }
 public static boolean sphere(double x,double y,double z,double radius,double forwardX,double forwardY,double forwardZ,double far){
  if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||!Double.isFinite(radius)||!Double.isFinite(far)||!Double.isFinite(forwardX)||!Double.isFinite(forwardY)||!Double.isFinite(forwardZ)||radius<0||far<=0)return false;
  double distance=x*x+y*y+z*z,range=far+radius;
  return Double.isFinite(distance)&&distance<=range*range&&x*forwardX+y*forwardY+z*forwardZ>=-radius;
 }
 public static int capacity(int maximum,float scale){int base=Math.max(1,Math.min(4096,maximum));float s=Float.isFinite(scale)?Math.max(.1f,Math.min(1,scale)):1;return Math.max(1,Math.min(base,Math.round(base*s)));}
}
