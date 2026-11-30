import dev.montana.knife.*;
import dev.montana.core.BoolSetting;
public final class KnifeVisualsTest {
 static int checks;static void ok(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
 static float[] a(KnifeMotion.Pose p){return new float[]{p.x(),p.y(),p.z(),p.rx(),p.ry(),p.rz(),p.left(),p.right()};}
 static void finite(KnifeMotion.Pose p){for(float f:a(p))ok(Float.isFinite(f),"non-finite pose");}
 static double distance(KnifeMotion.Pose a,KnifeMotion.Pose b){float[] x=a(a),y=a(b);double m=0;for(int i=0;i<8;i++)m=Math.max(m,Math.abs(x[i]-y[i]));return m;}
 static Skin[] skins(int i){return switch(i){case 1->Skin.BUTTERFLY;case 2->Skin.M9;case 3->Skin.HUNTSMAN;case 4->Skin.STILETTO;case 5->Skin.CANDY;case 6,7,8->Skin.FESTIVE;default->Skin.KARAMBIT;};}
 static void mesh(Mesh m){ok(m.n>0&&m.n<5000,"empty/excessive mesh");for(int i=0;i<m.n*12;i++)ok(Float.isFinite(m.pos[i]),"non-finite mesh vertex");for(int q=0;q<m.n;q++){double n=0;for(int j=0;j<3;j++){float v=m.nor[q*3+j];ok(Float.isFinite(v),"non-finite normal");n+=v*v;}ok(n>.5&&n<1.5,"invalid normal length");}}
 public static void main(String[] args){
  for(int type=0;type<9;type++){
   for(float p:new float[]{-1,0,.001f,.23f,.5f,.78f,1,2,Float.NaN,Float.POSITIVE_INFINITY}){finite(KnifeMotion.draw(type,p));finite(KnifeMotion.inspect(type,p));finite(KnifeMotion.attack(type,p,false));finite(KnifeMotion.attack(type,p,true));}
   for(int i=1;i<=20000;i++){
    float p=i/20000f,prev=(i-1)/20000f;
    ok(distance(KnifeMotion.inspect(type,p),KnifeMotion.inspect(type,prev))<.02,"inspect discontinuity");
    ok(distance(KnifeMotion.draw(type,p),KnifeMotion.draw(type,prev))<.02,"draw discontinuity");
    ok(distance(KnifeMotion.attack(type,p,false),KnifeMotion.attack(type,prev,false))<.02,"attack discontinuity");
   }
   for(int fps:new int[]{30,60,144,240})for(int sec=0;sec<3;sec++){
    long start=1_000_000_000L,now=start+sec*1_000_000_000L;
    float p=KnifeMotion.progress(now,start,2.1f);
    ok(distance(KnifeMotion.inspect(type,p),KnifeMotion.inspect(type,KnifeMotion.progress(now,start,2.1f)))==0,"frame-rate-dependent curve");
   }
   for(Skin s:skins(type))mesh(KnifeModels.build(type,s));
  }
  for(Skin s:Skin.BUTTERFLY){var p=KnifeModels.butterflyParts(s);mesh(p.blade());mesh(p.left());mesh(p.right());}
  ok(KnifeMotion.progress(1,0,1)==1,"idle clock");ok(KnifeMotion.progress(1,2,1)==0,"future clock");ok(KnifeMotion.progress(3,2,Float.NaN)==1,"invalid duration");
  ok(KnifeMotion.speed(Float.NaN)==1,"invalid speed");ok(KnifeMotion.speed(0)==.4f,"minimum speed");ok(KnifeMotion.speed(100)==2,"maximum speed");
  for(boolean enabled:new boolean[]{true,false}){BoolSetting b=new BoolSetting("Показывать руки с ножом",!enabled);b.set(enabled);BoolSetting c=new BoolSetting("Показывать руки с ножом",!enabled);c.load(b.save());ok(c.on()==enabled,"hands preference did not persist");c.toggle();ok(c.on()!=enabled,"hands preference toggle failed");}
  System.out.println("PASS KnifeVisualsTest checks="+checks+"; continuous finite curves, stable timestamps, all model/skin meshes, butterfly parts and persisted hands preference. NOT an in-game FPS/3D-skin test.");
 }
}