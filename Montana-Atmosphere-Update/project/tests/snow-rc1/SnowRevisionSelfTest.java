import dev.montana.util.*;
import dev.montana.fx.OrbitMath;
import dev.montana.knife.*;
import java.nio.file.*;
import java.io.*;
public final class SnowRevisionSelfTest {
 static int checks;
 static void check(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 static boolean finite(KnifeMotion.Pose p){return Float.isFinite(p.x())&&Float.isFinite(p.y())&&Float.isFinite(p.z())&&Float.isFinite(p.rx())&&Float.isFinite(p.ry())&&Float.isFinite(p.rz())&&Float.isFinite(p.left())&&Float.isFinite(p.right());}
 public static void main(String[]args)throws Exception{
  for(int a=0;a<256;a++){int base=(a<<24)|0xabcdef;for(int tint:new int[]{0x00ffffff,0x8090cfff,0xff123456})check((TintMath.blend(base,tint)>>>24)==a,"Skin alpha changed");}
  check(TintMath.blend(0xff123456,0x00ffffff)==0xff123456,"Zero tint");check(TintMath.blend(0xffabcdef,0xff123456)==0xff123456,"Full tint");
  for(int i=0;i<10000;i++){double phase=OrbitMath.phase(i/60.0,1);double y=OrbitMath.height(phase,1.8);check(y>=.46&&y<=1.27,"Orbit bounds");}
  check(OrbitMath.envelope(Double.NaN)==0,"Nonfinite envelope");
  for(int k=0;k<9;k++)for(int i=0;i<=200;i++){float t=i/200f;check(finite(KnifeMotion.draw(k,t)),"Draw pose");check(finite(KnifeMotion.inspect(k,t)),"Inspect pose");check(finite(KnifeMotion.attack(k,t,(i&1)==0)),"Attack pose");}
  for(int k=0;k<9;k++){check(finite(KnifeMotion.draw(k,Float.NaN)),"Invalid draw");check(finite(KnifeMotion.inspect(k,Float.POSITIVE_INFINITY)),"Invalid inspect");}
  Path dir=Files.createTempDirectory("montana-wallpaper-test"),good=dir.resolve("input.png"),target=dir.resolve("wallpaper.png");
  try{try(var out=new DataOutputStream(Files.newOutputStream(good))){out.writeLong(0x89504e470d0a1a0aL);out.writeInt(13);out.writeInt(0x49484452);out.writeInt(1920);out.writeInt(1080);}
   WallpaperFiles.install(good,target);check(Files.size(target)==24,"PNG copy");
   Files.writeString(good,"not a PNG");boolean rejected=false;try{WallpaperFiles.install(good,target);}catch(IOException e){rejected=true;}check(rejected,"Invalid PNG accepted");check(Files.size(target)==24,"Previous wallpaper lost");
   try(var out=new DataOutputStream(Files.newOutputStream(good))){out.writeLong(0x89504e470d0a1a0aL);out.writeInt(13);out.writeInt(0x49484452);out.writeInt(Integer.MAX_VALUE);out.writeInt(1080);}rejected=false;try{WallpaperFiles.validate(good);}catch(IOException e){rejected=true;}check(rejected,"Oversize PNG accepted");
  }finally{try(var paths=Files.list(dir)){for(Path p:paths.toList())Files.deleteIfExists(p);}Files.delete(dir);}
  System.out.println("PASS SnowRevisionSelfTest checks="+checks+" (logic only, no game rendering)");
 }
}
