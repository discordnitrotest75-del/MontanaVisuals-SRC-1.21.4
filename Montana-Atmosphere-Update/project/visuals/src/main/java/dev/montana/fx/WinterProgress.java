package dev.montana.fx;
/** Pure world-space reveal, independent of player/camera positions. */
public final class WinterProgress {
 private WinterProgress(){}
 public static float amount(double elapsed,double duration){
  if(!Double.isFinite(elapsed)||!Double.isFinite(duration)||duration<0)return 0;
  if(duration==0)return 1;
  double t=Math.max(0,Math.min(1,elapsed/duration));return (float)(t*t*(3-2*t));
 }
 public static int stage(float progress){return Float.isFinite(progress)?Math.max(0,Math.min(16,(int)Math.floor(progress*16))):0;}
 public static boolean covered(int x,int z,int stage){
  if(stage<=0)return false;if(stage>=16)return true;
  // 3x3 patches with a per-column offset: no camera/radius-dependent boundary.
  int px=Math.floorDiv(x,3),pz=Math.floorDiv(z,3);int h=px*0x1f1f1f1f^pz*0x5bd1e995;
  h^=h>>>15;h*=0x2c1b3c6d;h^=h>>>12;
  int threshold=(h>>>1)&15;return threshold<stage;
 }
}
