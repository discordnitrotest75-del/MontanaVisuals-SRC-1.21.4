package dev.montana.fx;
/** Pure arc-length coordinates: letters are clipped to the same segments as the ribbon. */
public final class RibbonMath {
 private RibbonMath(){}
 public static boolean clip(double segmentStart,double segmentEnd,double glyphStart,double glyphEnd,double[] out){
  if(out==null||out.length<2)throw new IllegalArgumentException("Two values required");
  if(!Double.isFinite(segmentStart)||!Double.isFinite(segmentEnd)||!Double.isFinite(glyphStart)||!Double.isFinite(glyphEnd)||segmentEnd<=segmentStart||glyphEnd<=glyphStart)return false;
  out[0]=Math.max(segmentStart,glyphStart);out[1]=Math.min(segmentEnd,glyphEnd);return out[1]-out[0]>1e-7;
 }
 public static double portion(double start,double end,double position){
  if(!Double.isFinite(start)||!Double.isFinite(end)||!Double.isFinite(position)||end<=start)return 0;
  return Math.max(0,Math.min(1,(position-start)/(end-start)));
 }
 public static double cycleStart(double distance,double period){return Double.isFinite(distance)&&Double.isFinite(period)&&period>.001?Math.floor(distance/period)*period:0;}
 public static void point(double ax,double ay,double az,double bx,double by,double bz,double start,double end,double position,double up,double[] out){
  if(out==null||out.length<3)throw new IllegalArgumentException("Three values required");
  double t=portion(start,end,position);out[0]=ax+(bx-ax)*t;out[1]=ay+(by-ay)*t+up;out[2]=az+(bz-az)*t;
 }
}
