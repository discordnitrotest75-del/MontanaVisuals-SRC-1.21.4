package dev.montana.render;
/** Compact pixel-art M, shared by the GUI and HUD. */
public final class PixelLogo {
 private static final String[] BITS={"1100011","1110111","1111111","1101011","1100011","1100011","1100011"};
 private PixelLogo(){}
 public static void draw(float x,float y,float size,int color){float p=size/7f;for(int row=0;row<7;row++)for(int col=0;col<7;col++)if(BITS[row].charAt(col)=='1')R2D.rect(x+col*p,y+row*p,p+0.05f,p+0.05f,0,color);}
}
