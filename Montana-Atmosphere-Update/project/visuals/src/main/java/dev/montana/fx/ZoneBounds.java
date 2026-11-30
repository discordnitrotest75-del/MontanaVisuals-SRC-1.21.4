package dev.montana.fx;
/** Integer-aligned cosmetic preview; axis 0=X, 1=Y, 2=Z. No server placement prediction. */
public final class ZoneBounds {
 private ZoneBounds(){}
 public static double[] box(double cx,double cy,double cz,int width,int height,int depth,int axis){
  if(!Double.isFinite(cx)||!Double.isFinite(cy)||!Double.isFinite(cz))throw new IllegalArgumentException("Finite centre required");
  if(width<1||height<1||depth<1||width>64||height>64||depth>64)throw new IllegalArgumentException("Dimensions 1..64 required");
  if(axis<0||axis>2)throw new IllegalArgumentException("Axis 0..2 required");
  int x=axis==0?height:width,y=axis==1?height:axis==0?width:depth,z=axis==2?height:depth;
  // A trap's up axis becomes the selected face normal; keep its other dimensions intact.
  if(axis==2){y=depth;z=height;}
  double a=Math.floor(cx-x*.5),b=Math.floor(cy-y*.5),c=Math.floor(cz-z*.5);
  return new double[]{a,b,c,a+x,b+y,c+z};
 }
}
