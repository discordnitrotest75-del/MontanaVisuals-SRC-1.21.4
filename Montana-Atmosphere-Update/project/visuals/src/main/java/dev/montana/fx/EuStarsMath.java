package dev.montana.fx;
public final class EuStarsMath {
 public static final double TAU=Math.PI*2;private EuStarsMath(){}
 public static double phase(double p,double dt,double degrees,double multiplier,boolean clockwise){if(!Double.isFinite(p))p=0;if(p<0||p>=TAU)p=((p%TAU)+TAU)%TAU;if(!Double.isFinite(dt)||dt<=0||!Double.isFinite(degrees)||degrees<=0)return p;double step=Math.min(.1,dt)*Math.min(1440,degrees)*Math.PI/180*Math.max(1,Math.min(8,Double.isFinite(multiplier)?multiplier:1))*(clockwise?-1:1);p=(p+step)%TAU;return p<0?p+TAU:p;}
 public static double boost(double elapsed,double duration,double amount){if(!Double.isFinite(elapsed)||!Double.isFinite(duration)||!Double.isFinite(amount)||elapsed<0||duration<=0||elapsed>=duration)return 1;double t=1-elapsed/duration;return 1+(Math.max(1,Math.min(8,amount))-1)*t*t*(3-2*t);}
 public static double x(int i,double angle,double inner){return Math.cos(-Math.PI/2+i*Math.PI/5+angle)*((i&1)==0?1:Math.max(.15,Math.min(.8,inner)));}
 public static double y(int i,double angle,double inner){return Math.sin(-Math.PI/2+i*Math.PI/5+angle)*((i&1)==0?1:Math.max(.15,Math.min(.8,inner)));}
}
