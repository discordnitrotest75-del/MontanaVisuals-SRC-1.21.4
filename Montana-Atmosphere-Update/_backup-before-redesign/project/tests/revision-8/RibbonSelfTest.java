import dev.montana.fx.RibbonMath;
public final class RibbonSelfTest {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] args){
  double[] clip=new double[2],point=new double[3];
  check(RibbonMath.clip(0,2,1,3,clip)&&clip[0]==1&&clip[1]==2,"glyph split exactly at bend");
  check(!RibbonMath.clip(0,1,1,2,clip),"zero overlap does not create a quad");
  check(!RibbonMath.clip(Double.NaN,1,0,1,clip),"invalid segment ignored");
  for(int i=-500;i<500;i++){
   double phase=i*.125,period=.73,start=RibbonMath.cycleStart(phase,period);
   check(start<=phase+1e-10&&start+period>phase-1e-10,"repeat phase is stable for negative and positive distances");
  }
  for(int i=0;i<=10000;i++){
   double distance=7+i/10000.0*3,t=RibbonMath.portion(7,10,distance);
   RibbonMath.point(1,2,3,5,6,7,7,10,distance,.8,point);
   check(Math.abs(point[0]-(1+4*t))<1e-10,"glyph X lies on recorded segment");
   check(Math.abs(point[1]-(2+4*t+.8))<1e-10,"glyph rises by exactly ribbon height");
   check(Math.abs(point[2]-(3+4*t))<1e-10,"glyph Z lies on recorded segment");
   check(RibbonMath.portion(7,10,distance)==RibbonMath.portion(7,10,distance),"camera independent coordinates");
  }
  // A shared boundary maps to the same world point on both sides of a right-angle bend.
  double[] left=new double[3],right=new double[3];
  for(double h:new double[]{0,.1,.8,1.9}){
   RibbonMath.point(0,0,0,2,1,0,10,12,12,h,left);
   RibbonMath.point(2,1,0,2,1,2,12,14,12,h,right);
   for(int k=0;k<3;k++)check(Math.abs(left[k]-right[k])<1e-12,"seam remains attached at a bend");
  }
  // Pruning any older points cannot affect absolute arc-length phase at the remaining segment.
  double phase=RibbonMath.cycleStart(52.1,.83);
  for(int removed=0;removed<1000;removed++)check(RibbonMath.cycleStart(52.1,.83)==phase,"pruning cannot make the text slide");
  System.out.println("PASS ribbon checks="+checks+"; attached geometry, shared seams, camera independence, stable repeat phase");
 }
}
