package dev.montana.fx;
import dev.montana.knife.Mesh;
/** Only boundary faces, in one-block cells. No world changes or collision replacement. */
public final class BlockZoneMesh {
 private BlockZoneMesh(){}
 private static int bounded(int n,int maximum){return Math.max(1,Math.min(maximum,n));}
 public static Mesh box(int width,int height,int depth){int w=bounded(width,11),h=bounded(height,8),d=bounded(depth,11);Mesh m=new Mesh();
  for(int x=0;x<w;x++)for(int y=0;y<h;y++){
   pane(m,new float[]{x,y,0},new float[]{x+1,y,0},new float[]{x+1,y+1,0},new float[]{x,y+1,0});
   pane(m,new float[]{x,y,d},new float[]{x+1,y,d},new float[]{x+1,y+1,d},new float[]{x,y+1,d});}
  for(int z=0;z<d;z++)for(int y=0;y<h;y++){
   pane(m,new float[]{0,y,z},new float[]{0,y,z+1},new float[]{0,y+1,z+1},new float[]{0,y+1,z});
   pane(m,new float[]{w,y,z},new float[]{w,y,z+1},new float[]{w,y+1,z+1},new float[]{w,y+1,z});}
  for(int x=0;x<w;x++)for(int z=0;z<d;z++){
   pane(m,new float[]{x,0,z},new float[]{x+1,0,z},new float[]{x+1,0,z+1},new float[]{x,0,z+1});
   pane(m,new float[]{x,h,z},new float[]{x+1,h,z},new float[]{x+1,h,z+1},new float[]{x,h,z+1});}
  return m;
 }
 public static Mesh cylinder(int radius,int height){int r=bounded(radius,20),h=bounded(height,8),n=(int)Math.ceil(Math.PI*2*r);Mesh m=new Mesh();
  for(int i=0;i<n;i++){double a=Math.PI*2*i/n,b=Math.PI*2*(i+1)/n;float x=(float)(Math.cos(a)*r),z=(float)(Math.sin(a)*r),xx=(float)(Math.cos(b)*r),zz=(float)(Math.sin(b)*r);
   for(int y=0;y<h;y++)pane(m,new float[]{x,y,z},new float[]{xx,y,zz},new float[]{xx,y+1,zz},new float[]{x,y+1,z});}
  return m;
 }
 private static float[] point(float[] a,float[] b,float[] c,float[] d,float u,float v){float[] p=new float[3];for(int k=0;k<3;k++)p[k]=a[k]*(1-u)*(1-v)+b[k]*u*(1-v)+c[k]*u*v+d[k]*(1-u)*v;return p;}
 private static void rect(Mesh m,float[] a,float[] b,float[] c,float[] d,float u0,float v0,float u1,float v1,int alpha){int color=(alpha<<24)|0xffffff;m.quad(point(a,b,c,d,u0,v0),point(a,b,c,d,u1,v0),point(a,b,c,d,u1,v1),point(a,b,c,d,u0,v1),color,color,color,color,null);}
 private static void pane(Mesh m,float[] a,float[] b,float[] c,float[] d){float lo=.009f,hi=.991f,t=.018f;
  rect(m,a,b,c,d,lo+t,lo+t,hi-t,hi-t,14);
  rect(m,a,b,c,d,lo,lo,hi,lo+t,85);rect(m,a,b,c,d,lo,hi-t,hi,hi,85);
  rect(m,a,b,c,d,lo,lo+t,lo+t,hi-t,85);rect(m,a,b,c,d,hi-t,lo+t,hi,hi-t,85);
 }
}
