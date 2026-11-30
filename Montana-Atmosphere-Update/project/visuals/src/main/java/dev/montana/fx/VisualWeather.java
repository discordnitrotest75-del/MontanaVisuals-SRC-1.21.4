package dev.montana.fx;
import net.minecraft.client.MinecraftClient;
/** Client-only smooth weather; does not overwrite server weather fields. */
public final class VisualWeather {
 private VisualWeather(){}
 private static Object world;private static float snow,rain,thunder;private static long rainAt,thunderAt;
 public static void clear(){world=null;snow=rain=thunder=0;rainAt=thunderAt=0;}
 public static void tick(){var mc=MinecraftClient.getInstance();if(mc.world!=world){world=mc.world;snow=rain=thunder=0;rainAt=thunderAt=0;}if(mc.isPaused())return;
  boolean on=mc.world!=null&&mc.world.getRegistryKey()==net.minecraft.world.World.OVERWORLD&&dev.montana.modules.Snowfall.I!=null&&dev.montana.modules.Snowfall.I.isEnabled();snow=SnowTransition.step(snow,on?1:0,.05,8);}
 public static float snow(){return SnowTransition.smooth(snow);}
 public static float rain(float original,float target){long now=System.nanoTime();if(rainAt==0)rain=original;double dt=rainAt==0?0:(now-rainAt)/1e9;rainAt=now;rain=SnowTransition.step(rain,Math.max(target,.75f*snow()),dt,8);return rain;}
 public static float thunder(float original,float target){long now=System.nanoTime();if(thunderAt==0)thunder=original;double dt=thunderAt==0?0:(now-thunderAt)/1e9;thunderAt=now;thunder=SnowTransition.step(thunder,target*(1-snow()),dt,8);return thunder;}
}
