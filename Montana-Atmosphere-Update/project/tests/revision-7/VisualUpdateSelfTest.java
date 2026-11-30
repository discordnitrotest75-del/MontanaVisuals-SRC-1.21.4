import dev.montana.fx.*;
public final class VisualUpdateSelfTest {
 static int checks;static void check(boolean ok,String name){checks++;if(!ok)throw new AssertionError(name);}
 public static void main(String[] args){
  for(int fps:new int[]{20,30,60,120,240}){
   float v=0;for(int i=0;i<fps*60;i++)v=SnowTransition.step(v,1,1.0/fps,60);
   check(Math.abs(v-1)<.0005,"accumulates continuously at all frame rates");
   for(int i=0;i<fps*60;i++)v=SnowTransition.step(v,0,1.0/fps,60);
   check(v<.0005,"reverses smoothly without a reload");
  }
  check(SnowTransition.step(Float.NaN,Float.NaN,.05,60)==0,"invalid values guarded");
  check(SnowTransition.step(.5f,1,Double.NaN,60)==.5f,"invalid clock ignored");
  check(SnowTransition.step(0,1,.05,0)==1,"instant mode explicit only");
  float prior=0;for(int i=0;i<=10000;i++){float v=SnowTransition.smooth(i/10000f);check(v>=prior&&v>=0&&v<=1,"continuous monotonic snow height");prior=v;}
  for(int x=-10;x<=10;x++)for(int y=-3;y<=3;y++)for(int z=-10;z<=10;z++)for(int axis=0;axis<3;axis++){
   double[] b=ZoneBounds.box(x+.5,y+.5,z+.5,5,4,7,axis);
   check(b.length==6,"six box bounds");for(double v:b)check(Double.isFinite(v)&&v==Math.floor(v),"finite block aligned bounds");
   check(b[3]-b[0]==(axis==0?4:5),"rotated X dimension");
   check(b[4]-b[1]==(axis==0?5:axis==1?4:7),"rotated Y dimension");
   check(b[5]-b[2]==(axis==2?4:7),"rotated Z dimension");
  }
  boolean bad=false;try{ZoneBounds.box(0,0,0,5,4,5,3);}catch(IllegalArgumentException e){bad=true;}check(bad,"invalid axis rejected");
  System.out.println("PASS visual update checks="+checks+"; continuous snow height, reversible transition, side-oriented zones");
 }
}
