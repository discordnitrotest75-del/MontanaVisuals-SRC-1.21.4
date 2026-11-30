package dev.montana.fx;
import dev.montana.knife.Mesh;
/** Cached original extruded stroke geometry. Local glyph is XY, thickness is Z. */
public final class CurrencyMesh {
 private CurrencyMesh(){}
 private static final Mesh EURO=euro(),DOLLAR=dollar();
 public static Mesh get(boolean dollar){return dollar?DOLLAR:EURO;}
 private static void stroke(Mesh m,double[][] points,double width){
  int n=points.length;float[][] left=new float[n][],right=new float[n][];
  for(int i=0;i<n;i++){
   double[] p=points[Math.max(0,i-1)],q=points[i],r=points[Math.min(n-1,i+1)];double ax=q[0]-p[0],ay=q[1]-p[1],bx=r[0]-q[0],by=r[1]-q[1];
   double al=Math.hypot(ax,ay),bl=Math.hypot(bx,by);if(al<1e-8){ax=bx;ay=by;al=bl;}if(bl<1e-8){bx=ax;by=ay;bl=al;}
   double nx=-ay/al-by/bl,ny=ax/al+bx/bl,len=Math.max(1e-8,Math.hypot(nx,ny));nx/=len;ny/=len;
   double scale=Math.min(width, width*.5/Math.max(.5,nx*(-by/bl)+ny*(bx/bl)));
   left[i]=new float[]{(float)(q[0]+nx*scale),(float)(q[1]+ny*scale),0};right[i]=new float[]{(float)(q[0]-nx*scale),(float)(q[1]-ny*scale),0};
  }
  for(int i=0;i<n-1;i++){
   face(m,left[i],left[i+1],right[i+1],right[i],.075f,.075f,.075f,.075f);
   face(m,right[i],right[i+1],left[i+1],left[i],-.075f,-.075f,-.075f,-.075f);
   face(m,left[i],left[i+1],left[i+1],left[i],-.075f,-.075f,.075f,.075f);
   face(m,right[i+1],right[i],right[i],right[i+1],-.075f,-.075f,.075f,.075f);
  }
  roundEnd(m,points[0],points[1],width,false);
  roundEnd(m,points[n-1],points[n-2],width,true);
 }
 private static void roundEnd(Mesh m,double[] end,double[] inward,double width,boolean last){
  double angle=Math.atan2(inward[1]-end[1],inward[0]-end[0])+Math.PI*.5,r=width*.5;
  float[] center={(float)end[0],(float)end[1],0};
  for(int i=0;i<6;i++){
   double a=angle+Math.PI*i/6,b=angle+Math.PI*(i+1)/6;
   float[] p={(float)(end[0]+Math.cos(a)*r),(float)(end[1]+Math.sin(a)*r),0},q={(float)(end[0]+Math.cos(b)*r),(float)(end[1]+Math.sin(b)*r),0};
   face(m,center,p,q,center,.075f,.075f,.075f,.075f);face(m,center,q,p,center,-.075f,-.075f,-.075f,-.075f);
   face(m,p,q,q,p,-.075f,-.075f,.075f,.075f);
  }
 }
 private static void face(Mesh m,float[] a,float[] b,float[] c,float[] d,float az,float bz,float cz,float dz){m.quad(new float[]{a[0],a[1],az},new float[]{b[0],b[1],bz},new float[]{c[0],c[1],cz},new float[]{d[0],d[1],dz},-1,-1,-1,-1,null);}
 private static Mesh euro(){Mesh m=new Mesh();double[][] arc=new double[33][2];for(int i=0;i<33;i++){double a=Math.toRadians(52+256.0*i/32);arc[i][0]=Math.cos(a)*.70;arc[i][1]=Math.sin(a)*.88;}stroke(m,arc,.22);
  stroke(m,new double[][]{{-.88,.22},{.38,.22}},.15);stroke(m,new double[][]{{-.88,-.17},{.30,-.17}},.15);return m;}
 private static void cubic(double[][] points,int offset,double x0,double y0,double x1,double y1,double x2,double y2,double x3,double y3){for(int i=0;i<=14;i++){double t=i/14.,u=1-t;points[offset+i][0]=u*u*u*x0+3*u*u*t*x1+3*u*t*t*x2+t*t*t*x3;points[offset+i][1]=u*u*u*y0+3*u*u*t*y1+3*u*t*t*y2+t*t*t*y3;}}
 private static Mesh dollar(){Mesh m=new Mesh();double[][] curve=new double[29][2];cubic(curve,0,.58,.67,-.4,1.28,-.99,.27,0,.02);cubic(curve,14,0,.02,1.07,-.24,.46,-1.18,-.61,-.64);stroke(m,curve,.23);stroke(m,new double[][]{{0,-1.04},{0,1.04}},.14);return m;}
 public static double[] rotation(double yaw,double pitch,double roll){double[] out=new double[9];rotation(yaw,pitch,roll,out);return out;}
 public static void rotation(double yaw,double pitch,double roll,double[] out){double cr=Math.cos(roll),sr=Math.sin(roll),cp=Math.cos(pitch),sp=Math.sin(pitch),cy=Math.cos(yaw),sy=Math.sin(yaw);out[0]=cy*cr+sy*sp*sr;out[1]=-cy*sr+sy*sp*cr;out[2]=sy*cp;out[3]=cp*sr;out[4]=cp*cr;out[5]=-sp;out[6]=-sy*cr+cy*sp*sr;out[7]=sy*sr+cy*sp*cr;out[8]=cy*cp;}
 public static void transform(float[] source,int offset,double yaw,double pitch,double roll,double size,double x,double y,double z,double[] out){transform(source,offset,rotation(yaw,pitch,roll),size,x,y,z,out);}
 public static void transform(float[] source,int offset,double[] m,double size,double x,double y,double z,double[] out){
  for(int i=0;i<4;i++){double a=source[offset+i*3],b=source[offset+i*3+1],c=source[offset+i*3+2];out[i*3]=x+(m[0]*a+m[1]*b+m[2]*c)*size;out[i*3+1]=y+(m[3]*a+m[4]*b+m[5]*c)*size;out[i*3+2]=z+(m[6]*a+m[7]*b+m[8]*c)*size;}
 }
}
