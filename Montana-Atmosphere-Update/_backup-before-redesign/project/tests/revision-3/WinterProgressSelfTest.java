import dev.montana.fx.WinterProgress;
public final class WinterProgressSelfTest {
 static int checks;static void check(boolean ok){checks++;if(!ok)throw new AssertionError("winter check "+checks);}
 public static void main(String[] args){
  check(WinterProgress.amount(0,60)==0);check(WinterProgress.amount(60,60)==1);check(WinterProgress.amount(120,60)==1);check(WinterProgress.amount(0,0)==1);
  check(WinterProgress.amount(Double.NaN,60)==0);check(WinterProgress.amount(1,Double.POSITIVE_INFINITY)==0);check(WinterProgress.stage(Float.NaN)==0);
  float last=0;for(int t=0;t<=6000;t++){float p=WinterProgress.amount(t*.01,60);check(p>=last&&p<=1);last=p;}
  for(int x=-200;x<=200;x+=3)for(int z=-200;z<=200;z+=3){
   check(!WinterProgress.covered(x,z,0));check(WinterProgress.covered(x,z,16));boolean seen=false;
   for(int stage=0;stage<=16;stage++){boolean a=WinterProgress.covered(x,z,stage);check(a==WinterProgress.covered(x,z,stage));check(!seen||a);if(a)seen=true;}
  }
  check(WinterProgress.stage(-1)==0);check(WinterProgress.stage(2)==16);
  System.out.println("PASS winter-world checks="+checks+"; world coordinates, monotonic reveal, finite timing");
 }
}
