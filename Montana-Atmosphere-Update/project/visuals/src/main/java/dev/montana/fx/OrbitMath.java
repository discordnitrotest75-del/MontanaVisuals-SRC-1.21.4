package dev.montana.fx;
/** Animation only. No targeting, aim, reach, damage or packet decisions. */
public final class OrbitMath {
 private OrbitMath(){}
 public static double phase(double seconds,double speed){if(!Double.isFinite(seconds)||!Double.isFinite(speed))return 0;return (seconds*Math.max(0,Math.min(4,speed)))%(Math.PI*2);}
 public static double height(double phase,double entityHeight){return Math.max(.1,entityHeight)*(.48+.22*Math.sin(phase*.8));}
 public static float envelope(double t){if(!Double.isFinite(t))return 0;double a=Math.max(0,Math.min(1,t));return (float)(a*a*(3-2*a));}
}
