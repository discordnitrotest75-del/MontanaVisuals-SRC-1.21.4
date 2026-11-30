package dev.montana.gui;

import dev.montana.Montana;
import dev.montana.render.Colors;
import dev.montana.render.R2D;
import net.minecraft.util.Identifier;

/** Menu snowfall for the lock and title screens: near flakes are real crystals from the snowflake atlas, far ones soft bokeh. One draw call, no allocation. */
final class MenuSnow {
 private MenuSnow(){}
 private static final Identifier FLAKES=Identifier.of("montana","textures/misc/snowflakes.png");
 private static float hash(int i,int salt){int h=i*374761393+salt*668265263;h=(h^(h>>>13))*1274126177;h^=h>>>16;return (h&0xffffff)/16777216f;}
 private static void cell(float x,float y,float size,float rot,float squash,float px,float py,float cs,int color){
  R2D.sprite(x,y,size,rot,squash,(px+.5f)/512f,(py+.5f)/512f,(px+cs-.5f)/512f,(py+cs-.5f)/512f,color);
 }
 static void draw(float w,float h,float alpha){
  if(alpha<=0.01f)return;float t=Montana.time();float old=R2D.alpha;
  R2D.alpha=1f;
  R2D.spritesBegin(FLAKES);
  var th=dev.montana.modules.ThemeModule.I;float amount=th==null?1f:th.snowAmount.f(),wind=th==null?.3f:th.snowWind.f();
  int count=(int)(130*amount);
  for(int i=0;i<count;i++){
   float depth=.35f+.65f*hash(i,7),speed=14+34*depth;
   float drift=(t*wind*22*depth)%(w+40);float x=(hash(i,1)*(w+40)+drift)%(w+40)-20+(float)Math.sin(t*(.4f+.5f*hash(i,8))+i)*10*depth;
   float y=((hash(i,2)*(h+20))+t*speed)%(h+20)-10;
   int color=Colors.withAlphaF(0xffffff,Math.min(1f,old*alpha*(.3f+.62f*depth)));
   if(depth>.78f){
    int v=(int)(hash(i,3)*8)&7;float size=4.5f+5.5f*(depth-.78f)/.22f;
    float rot=hash(i,4)*6.2832f+t*(hash(i,5)-.5f)*1.1f;
    float squash=.6f+.4f*Math.abs((float)Math.cos(t*(.35f+.5f*hash(i,6))+i));
    if(size>8)cell(x,y,size,rot,squash,v*64,256,64,color);else cell(x,y,size,rot,squash,v*32,320,32,color);
   }else{
    float size=1.7f+3.1f*depth;
    cell(x,y,size,0,1,depth<.55f?64:0,384,64,color);
   }
  }
  R2D.spritesEnd();
  R2D.alpha=old;
 }
}
