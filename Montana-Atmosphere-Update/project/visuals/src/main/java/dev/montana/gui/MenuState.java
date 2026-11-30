package dev.montana.gui;
import java.util.Arrays;
public final class MenuState {
 public static final int COSMETIC_TABS=7;
 private MenuState(){}
 public static int tab(int value,int count){return count<=0?0:Math.max(0,Math.min(count-1,value));}
 public static float scroll(float v){return Float.isFinite(v)?Math.max(0,Math.min(1000000,v)):0;}
 public static void copyScroll(float[] source,float[] target){if(target==null)return;if(source==target){for(int i=0;i<target.length;i++)target[i]=scroll(target[i]);return;}Arrays.fill(target,0);if(source!=null)for(int i=0,n=Math.min(source.length,target.length);i<n;i++)target[i]=scroll(source[i]);}
}
