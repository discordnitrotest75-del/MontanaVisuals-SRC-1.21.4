package dev.montana.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

/**
 * The Montana mark: the pixel M with a grey rim (textures/gui/logo_*.png, background cut out), shared by the GUI and
 * the HUD. Drawn from the smallest texture that is still sharp at the current size, with a soft white glow behind it.
 * The mark keeps its own proportions inside the size x size box the callers reserve.
 */
public final class PixelLogo {
 private static final int[] SIZES={32,64,256};
 private static final Identifier[] TEX=new Identifier[SIZES.length];
 private static final boolean[] FILTERED=new boolean[SIZES.length];
 /** Visible mark in each texture (2 px transparent border around it). */
 private static final float ASPECT=734f/615f;
 static{for(int i=0;i<SIZES.length;i++)TEX[i]=Identifier.of("montana","textures/gui/logo_"+SIZES[i]+".png");}
 private PixelLogo(){}

 /** The mark inside the box (x, y, size, size) with the default glow. */
 public static void draw(float x,float y,float size,int color){draw(x,y,size,color,1f);}

 /** glow 0 = none, 1 = the standard soft glow. */
 public static void draw(float x,float y,float size,int color,float glow){
  if(size<=0)return;
  float w=size*1.12f,h=w/ASPECT,cx=x+size/2,cy=y+size/2;
  if(glow>0.01f){
   int a=Math.round(((color>>>24)/255f)*glow*60);
   if(a>0){R2D.glowCircle(cx,cy,size*.30f,size*.85f,(a<<24)|0xffffff);R2D.glowCircle(cx,cy,size*.18f,size*.40f,((a/2)<<24)|0xffffff);}
  }
  float px=w*R2D.unit();int i=0;while(i<SIZES.length-1&&SIZES[i]<px*1.15f)i++;
  Identifier id=TEX[i];
  if(!FILTERED[i]){FILTERED[i]=true;try{MinecraftClient.getInstance().getTextureManager().getTexture(id).setFilter(true,false);}catch(Exception ignored){}}
  // the textures carry a 2 px clear border: map the visible mark onto w x h
  float tw=SIZES[i]+4,th=Math.round(SIZES[i]/ASPECT)+4;
  float ew=w*tw/(tw-4),eh=h*th/(th-4);
  R2D.spritesBegin(id);
  R2D.sprite(cx,cy,ew/2,0,eh/ew,0,0,1,1,color);
  R2D.spritesEnd();
 }
}
