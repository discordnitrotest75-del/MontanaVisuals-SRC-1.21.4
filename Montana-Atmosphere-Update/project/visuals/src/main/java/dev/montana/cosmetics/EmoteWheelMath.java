package dev.montana.cosmetics;
/** Angle selection shared by render/input; slot zero starts at twelve o'clock. */
public final class EmoteWheelMath {
 private EmoteWheelMath(){}
 public static int slot(double dx,double dy,double inner,double outer){
  if(!Double.isFinite(dx)||!Double.isFinite(dy)||!Double.isFinite(inner)||!Double.isFinite(outer)||inner<0||outer<=inner)return -1;
  double d=Math.hypot(dx,dy);if(d<inner||d>outer)return -1;
  double a=Math.atan2(dy,dx)+Math.PI/2+Math.PI/8;
  return Math.floorMod((int)Math.floor(a/(Math.PI/4)),8);
 }
}
