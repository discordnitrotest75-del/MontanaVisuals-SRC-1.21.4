package dev.montana.fx;
public final class SkyMotion {
 public static final double PERIOD=Math.PI*2;
 private SkyMotion(){}
 public static double advance(double p,double seconds,double speed){if(!Double.isFinite(p))p=0;if(p<0||p>=PERIOD)p=((p%PERIOD)+PERIOD)%PERIOD;if(!Double.isFinite(seconds)||seconds<=0||!Double.isFinite(speed)||speed<=0)return p;return(p+Math.min(seconds,.25)*Math.min(speed,3)*.018)%PERIOD;}
}
