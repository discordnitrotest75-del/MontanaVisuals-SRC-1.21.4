import dev.montana.cosmetics.EmoteCatalog;
import dev.montana.cosmetics.EmoteTimeline;
import dev.montana.knife.*;
public final class HolidaySelfTest {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  check(EmoteCatalog.size()==16,"16 dances");check(EmoteCatalog.choices()[0].equals("Нет"),"stop choice");
  String[] copy=EmoteCatalog.names();copy[0]="changed";check(EmoteCatalog.at(0).equals("Волна"),"catalog immutable");
  java.util.Set<String> unique=new java.util.HashSet<>();
  for(String name:EmoteCatalog.names()){
   check(unique.add(name),"unique dance");float[] out=new float[18];
   for(int k=0;k<=800;k++){double seconds=k*.01;float[] p=EmoteTimeline.sampleInto(name,seconds,8,1,out);check(p==out,"buffer reused");
    for(float v:p)check(Float.isFinite(v)&&Math.abs(v)<=3.15,"finite bounded angle");
    if(k==0||k==800)for(float v:p)check(v==0,"neutral endpoints");
    float[] q=EmoteTimeline.sample(name,seconds,8,1);for(int i=0;i<18;i++)check(p[i]==q[i],"equivalent allocating sampler");
   }
  }
  for(int model=6;model<=8;model++)for(Skin skin:Skin.FESTIVE){Mesh m=KnifeModels.build(model,skin);check(m.n>24&&m.n<2000,"bounded nonempty mesh");
   for(int i=0;i<m.n*12;i++)check(Float.isFinite(m.pos[i])&&Math.abs(m.pos[i])<1,"finite weapon coordinates");
   for(int i=0;i<m.n;i++){double x=m.nor[i*3],y=m.nor[i*3+1],z=m.nor[i*3+2];check(Math.abs(x*x+y*y+z*z-1)<.001,"unit normals");}
  }
  System.out.println("PASS holiday checks="+checks+"; 16 dances, reused poses, 9 festive weapon meshes");
 }
}
