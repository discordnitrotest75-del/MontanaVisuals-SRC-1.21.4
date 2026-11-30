import dev.montana.knife.*;
import dev.montana.cosmetics.EmoteTimeline;
import dev.montana.util.ImageClipboard;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.*;
public class FeatureSelfTest {
 static int checks;
 static void check(boolean x,String label){if(!x)throw new AssertionError(label);checks++;}
 public static void main(String[] args)throws Exception{
  for(Skin skin:Skin.CANDY){Mesh m=KnifeModels.build(5,skin);check(m.n>=150&&m.n<=300,"Candy bounded geometry");float low=Float.MAX_VALUE,high=-Float.MAX_VALUE,maxX=-Float.MAX_VALUE;
   for(int q=0;q<m.n;q++){for(int i=0;i<12;i++){float v=m.pos[q*12+i];check(Float.isFinite(v),"Mesh coordinate finite");if(i%3==1){low=Math.min(low,v);high=Math.max(high,v);}if(i%3==0)maxX=Math.max(maxX,v);}for(int i=0;i<3;i++)check(Float.isFinite(m.nor[q*3+i]),"Normal finite");}
   check(high>.30&&low<-.20&&maxX>.12,"Distinct candy hook and stem");
  }
  for(int model=0;model<5;model++)check(KnifeModels.build(model,Skin.KARAMBIT[0]).n>0,"Old knife regression");
  Set<Integer> hashes=new HashSet<>();
  for(String dance:new String[]{"Волна","Шаффл","Робот","Победа"}){
   hashes.add(Arrays.hashCode(EmoteTimeline.sample(dance,1.1,8,1)));
   for(double time:new double[]{-1,0,.01,.2,1,4,7.9,8,9,Double.NaN}){
    float[] p=EmoteTimeline.sample(dance,time,8,1);check(p.length==18,"Pose shape");for(float v:p){check(Float.isFinite(v)&&Math.abs(v)<3.5,"Finite bounded emote");if(time<=0||time>=8||Double.isNaN(time))check(v==0,"Inactive pose neutral");}
   }
  }
  check(hashes.size()==4,"Four genuinely distinct pose curves");
  Path png=Files.createTempFile("montana-clipboard-test-",".png");try{BufferedImage im=new BufferedImage(2,2,BufferedImage.TYPE_INT_ARGB);ImageIO.write(im,"PNG",png.toFile());check(!ImageClipboard.copy(png),"Headless clipboard degrades safely");check(Files.size(png)>0,"Screenshot PNG preserved");}finally{Files.deleteIfExists(png);}
  Mesh mesh=KnifeModels.build(5,Skin.CANDY[0]);StringBuilder out=new StringBuilder("{\"faces\":[");for(int q=0;q<mesh.n;q++){if(q>0)out.append(',');out.append("{\"v\":[");for(int v=0;v<4;v++){if(v>0)out.append(',');out.append('[').append(mesh.pos[q*12+v*3]).append(',').append(mesh.pos[q*12+v*3+1]).append(',').append(mesh.pos[q*12+v*3+2]).append(']');}out.append("],\"color\":").append(mesh.col[q*4]&0xffffff).append('}');}out.append("]}");Files.writeString(Path.of(args[0]),out);
  System.out.println("PASS dependency-free checks="+checks);
 }
}
