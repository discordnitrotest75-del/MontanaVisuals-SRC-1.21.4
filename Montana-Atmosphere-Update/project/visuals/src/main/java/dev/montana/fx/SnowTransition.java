package dev.montana.fx;
/** Continuous, finite, reversible transition; never quantized into mesh-reload stages. */
public final class SnowTransition {
 private SnowTransition(){}
 public static float step(float current,float target,double seconds,double duration){
  if(!Float.isFinite(current))current=0;if(!Float.isFinite(target))target=0;
  current=Math.max(0,Math.min(1,current));target=Math.max(0,Math.min(1,target));
  if(!Double.isFinite(seconds)||seconds<=0)return current;
  if(!Double.isFinite(duration)||duration<=0)return target;
  float d=(float)(Math.min(.1,seconds)/duration);return current<target?Math.min(target,current+d):Math.max(target,current-d);
 }
 public static float smooth(float t){t=Float.isFinite(t)?Math.max(0,Math.min(1,t)):0;return t*t*(3-2*t);}
}
