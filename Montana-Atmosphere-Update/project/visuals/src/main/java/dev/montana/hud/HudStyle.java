package dev.montana.hud;
import dev.montana.render.*;
import dev.montana.modules.ThemeModule;
/** Shared Montana panel treatment for movable HUD elements. */
public final class HudStyle {
 private HudStyle(){}
 public static void panel(float x,float y,float w,float h,float radius){
  // Montana plate (HudKit): dark, slightly see-through, faint rim; snow only when the user turns it on.
  HudKit.plate(x,y,w,h,radius);
  snowCap(x,y,w,h,radius);
 }

 private static boolean upgraded;
 /** Once per install: the new plates are the default look, so switch "Минимализм" to "Обычный" a single time. */
 public static void upgradeOnce(){
  if(upgraded||ThemeModule.I==null)return;upgraded=true;
  try{var flag=dev.montana.Montana.dir().resolve("hud-plates-v1.applied");if(java.nio.file.Files.exists(flag))return;
   ThemeModule.I.hudStyle.set("Обычный");dev.montana.core.ConfigManager.saveState();
   java.nio.file.Files.createDirectories(flag.getParent());java.nio.file.Files.writeString(flag,"HUD plates on\n");
  }catch(Exception e){dev.montana.Montana.LOG.warn("HUD style upgrade",e);}
 }
 /** Legacy overload: assumes a full-height panel. */
 public static void snowCap(float x,float y,float w,float radius){snowCap(x,y,w,40,radius);}

 /**
  * Snow lying on top of a HUD element: a soft drift with bumps, a cool shadow and a few icicles.
  * Everything scales with the element height, so small keys and pills get a thin dusting instead of a fat cap
  * that covers half of the element and makes it look squashed. Icicles only on tall, wide panels.
  */
 public static void snowCap(float x,float y,float w,float h,float radius){
  if(ThemeModule.I==null||!ThemeModule.I.hudSnow.on()||w<16||h<10)return;
  float k=Math.max(.45f,Math.min(1f,h/44f));
  float inset=Math.max(2.5f,radius*.55f),len=w-inset*2;if(len<8)return;
  int seed=Math.round(w*7.31f)*92821+Math.round(x*3.17f)*68917+Math.round(y*1.93f)*31;
  R2D.rect(x+inset,y+.5f*k,len,2.4f*k,1.2f*k,0x266f86a6);
  R2D.rect(x+inset,y-1.7f*k,len,3.6f*k,1.8f*k,0xf2f6faff);
  int n=Math.max(2,(int)(len/(15*k+4)));
  for(int i=0;i<n;i++){
   float t=(i+.5f)/n+(hash(seed+i*7)-.5f)*.55f/n,edge=1-Math.abs(t-.5f)*1.2f;
   float r=Math.max(1.1f*k,(1.3f+hash(seed+i*13)*2.1f)*edge*k);
   R2D.circle(x+inset+len*t,y-1.0f*k,r,0xfff7faff);
  }
  R2D.rect(x+inset+1.5f,y-1.5f*k,len*.42f,.9f*k,.45f,0x8cffffff);
  if(h<44||len<40)return;
  int ic=Math.max(1,(int)(len/40));
  for(int i=0;i<ic;i++){float t=hash(seed+i*29+5),cx=x+inset+3+(len-6)*t,lh=Math.min(h*.16f,(2f+hash(seed+i*41)*3.4f)*k);R2D.rect(cx-.7f,y+1.4f*k,1.4f,lh,.7f,0xb4e4f1ff);}
 }
 private static float hash(int n){n=(n<<13)^n;return ((n*(n*n*15731+789221)+1376312589)&0x7fffffff)/2147483647f;}
 public static void separator(float x,float y,float w){R2D.rect(x,y,w,1,0,0x14ffffff);}
}
