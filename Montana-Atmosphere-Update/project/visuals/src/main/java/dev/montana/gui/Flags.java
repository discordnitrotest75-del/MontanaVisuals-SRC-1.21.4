package dev.montana.gui;

import dev.montana.render.R2D;

/** Tiny vector flags for the language list (drawn from rectangles, no textures). */
final class Flags {
 private Flags(){}
 static void draw(String code,float x,float y,float w,float h){
  R2D.pushScissor(x,y,w,h);
  switch(code){
   case "RU"->h3(x,y,w,h,0xffffffff,0xff1c3faa,0xffd52b1e);
   case "UK"->{R2D.rect(x,y,w,h/2,0,0xff0057b7);R2D.rect(x,y+h/2,w,h/2,0,0xffffd700);}
   case "DE"->h3(x,y,w,h,0xff000000,0xffdd0000,0xffffce00);
   case "FR"->v3(x,y,w,h,0xff0055a4,0xffffffff,0xffef4135);
   case "IT"->v3(x,y,w,h,0xff009246,0xffffffff,0xffce2b37);
   case "ES"->{R2D.rect(x,y,w,h,0,0xffaa151b);R2D.rect(x,y+h/4,w,h/2,0,0xfff1bf00);}
   case "PL"->{R2D.rect(x,y,w,h/2,0,0xffffffff);R2D.rect(x,y+h/2,w,h/2,0,0xffdc143c);}
   case "TR"->{R2D.rect(x,y,w,h,0,0xffe30a17);float r=h*.3f,cx=x+w*.38f,cy=y+h/2;R2D.circle(cx,cy,r,0xffffffff);R2D.circle(cx+r*.25f,cy,r*.8f,0xffe30a17);R2D.circle(cx+r*1.25f,cy,r*.28f,0xffffffff);}
   case "JP"->{R2D.rect(x,y,w,h,0,0xffffffff);R2D.circle(x+w/2,y+h/2,h*.3f,0xffbc002d);}
   default->{// EN: simplified Union Jack
    R2D.rect(x,y,w,h,0,0xff012169);
    R2D.line(x,y,x+w,y+h,h*.2f,0xffffffff);R2D.line(x,y+h,x+w,y,h*.2f,0xffffffff);
    R2D.line(x,y,x+w,y+h,h*.07f,0xffc8102e);R2D.line(x,y+h,x+w,y,h*.07f,0xffc8102e);
    R2D.rect(x+w/2-h*.17f,y,h*.34f,h,0,0xffffffff);R2D.rect(x,y+h*.33f,w,h*.34f,0,0xffffffff);
    R2D.rect(x+w/2-h*.1f,y,h*.2f,h,0,0xffc8102e);R2D.rect(x,y+h*.4f,w,h*.2f,0,0xffc8102e);
   }
  }
  R2D.popScissor();
  R2D.outline(x,y,w,h,2,1,0x30ffffff);
 }
 private static void h3(float x,float y,float w,float h,int a,int b,int c){float s=h/3;R2D.rect(x,y,w,s+.5f,0,a);R2D.rect(x,y+s,w,s+.5f,0,b);R2D.rect(x,y+2*s,w,h-2*s,0,c);}
 private static void v3(float x,float y,float w,float h,int a,int b,int c){float s=w/3;R2D.rect(x,y,s+.5f,h,0,a);R2D.rect(x+s,y,s+.5f,h,0,b);R2D.rect(x+2*s,y,w-2*s,h,0,c);}
}
