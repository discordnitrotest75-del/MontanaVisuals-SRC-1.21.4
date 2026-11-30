package dev.montana.util;
import java.lang.reflect.Method;
/** Cache Iris API lookup and poll infrequently rather than throwing reflection errors every frame. */
public final class Compat {
 private static boolean lookedUp;
 private static Method instanceMethod, inUseMethod;
 private static volatile long nextCheck;
 private static volatile boolean cached;
 private Compat(){}
 public static boolean shaderPackActive(){
  long now=System.nanoTime();
  if(now<nextCheck)return cached;
  synchronized(Compat.class){
   now=System.nanoTime();if(now<nextCheck)return cached;
   if(!lookedUp){
    lookedUp=true;
    try{Class<?> c=Class.forName("net.irisshaders.iris.api.v0.IrisApi");instanceMethod=c.getMethod("getInstance");inUseMethod=c.getMethod("isShaderPackInUse");}
    catch(ReflectiveOperationException|LinkageError ignored){instanceMethod=null;inUseMethod=null;}
   }
   if(instanceMethod!=null)try{cached=Boolean.TRUE.equals(inUseMethod.invoke(instanceMethod.invoke(null)));}catch(ReflectiveOperationException|LinkageError ignored){cached=false;}
   nextCheck=now+250_000_000L;
   return cached;
  }
 }
}
