import dev.montana.fx.CurrencyMesh;
import dev.montana.fx.BlockZoneMesh;
import dev.montana.cosmetics.EmoteWheelMath;
import dev.montana.knife.Mesh;
import java.nio.file.*;
public class CombatRevisionSelfTest {
 static int checks;static void check(boolean b,String name){checks++;if(!b)throw new AssertionError(name);}
 public static void main(String[] args)throws Exception{
  check(EmoteWheelMath.slot(0,0,50,200)==-1,"wheel deadzone");check(EmoteWheelMath.slot(300,0,50,200)==-1,"outside wheel");check(EmoteWheelMath.slot(Double.NaN,0,50,200)==-1,"invalid mouse");
  for(int slot=0;slot<8;slot++){double angle=-Math.PI/2+slot*Math.PI/4;check(EmoteWheelMath.slot(Math.cos(angle)*120,Math.sin(angle)*120,50,200)==slot,"slot centre");
   for(int t=-20;t<=20;t++){double a=angle+t*Math.PI/180;check(EmoteWheelMath.slot(Math.cos(a)*120,Math.sin(a)*120,50,200)==slot,"sector interiors");}}
  for(int width:new int[]{3,4,5,11})for(int height:new int[]{1,4,8}){
   Mesh m=BlockZoneMesh.box(width,height,width);check(m.n==10*(2*width*height+width*width),"boundary cells, no interior faces");
   boolean bottom=false,top=false;for(int i=0;i<m.n*12;i++){float v=m.pos[i];check(Float.isFinite(v),"zone finite");int axis=i%3;check(v>=0&&v<=(axis==1?height:width)+.0001,"zone fits selected dimensions");if(axis==1){bottom|=v==0;top|=v==height;}}
   check(bottom&&top,"full height with floor and ceiling");
   for(int i=0;i<m.n;i++)check((m.col[i*4]>>>24)<=85,"nearly transparent block faces");
  }
  Mesh dust=BlockZoneMesh.cylinder(10,3);check(dust.n==(int)Math.ceil(20*Math.PI)*3*5,"dust boundary ten block radius");
  for(int i=0;i<dust.n*12;i+=3)check(Math.hypot(dust.pos[i],dust.pos[i+2])<=10.00001,"dust does not exceed selected radius");
  StringBuilder json=new StringBuilder("[");
  for(int kind=0;kind<2;kind++){Mesh m=CurrencyMesh.get(kind==1);check(m.n>=120&&m.n<=320,"bounded 3D faces");check(m==CurrencyMesh.get(kind==1),"mesh cached");
   double lowZ=9,highZ=-9;for(int i=0;i<m.n*12;i++){check(Float.isFinite(m.pos[i]),"finite vertex");if(i%3==2){lowZ=Math.min(lowZ,m.pos[i]);highZ=Math.max(highZ,m.pos[i]);}}
   check(highZ-lowZ>.1,"real extrusion thickness");double[] out=new double[12];
   for(int f=0;f<m.n;f++)for(int step=0;step<18;step++){
    CurrencyMesh.transform(m.pos,f*12,step*.35,step*.18,-step*.27,.2,0,1,0,out);
    for(double v:out)check(Double.isFinite(v),"transformed finite");
    for(int v=0;v<4;v++){double x=m.pos[f*12+v*3],y=m.pos[f*12+v*3+1],z=m.pos[f*12+v*3+2];double expected=(x*x+y*y+z*z)*.04,actual=out[v*3]*out[v*3]+(out[v*3+1]-1)*(out[v*3+1]-1)+out[v*3+2]*out[v*3+2];check(Math.abs(actual-expected)<1e-7,"rigid transform preserves mesh");}
   }
   for(int f=0;f<m.n;f++){CurrencyMesh.transform(m.pos,f*12,.5,-Math.PI/2,0,.2,0,.024,0,out);for(int v=0;v<4;v++)check(out[v*3+1]>=0,"lying symbol stays above floor");}
   if(kind>0)json.append(',');json.append("{\"kind\":").append(kind).append(",\"faces\":[");for(int f=0;f<m.n;f++){if(f>0)json.append(',');json.append('[');for(int k=0;k<12;k++){if(k>0)json.append(',');json.append(m.pos[f*12+k]);}json.append(']');}json.append("]}");
  }
  json.append(']');if(args.length>0)Files.writeString(Path.of(args[0]),json);
  System.out.println("PASS combat revision checks="+checks+"; currency meshes and radial targets");
 }
}
