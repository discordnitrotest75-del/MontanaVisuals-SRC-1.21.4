package dev.montana.fx;
/** Absolute block-anchored UVs; never seed a wet material from the camera/player. */
public final class WetSurfaceMath {
 private WetSurfaceMath(){}
 public static float coordinate(int block){return Math.floorMod(block,4096);}
 public static boolean accepts(boolean always,boolean coveredAllowed,boolean skyVisible,boolean raining,boolean rainBiome){
  return always?(coveredAllowed||skyVisible):(skyVisible&&raining&&rainBiome);
 }
}
