import dev.montana.hud.LyricChunks;
import dev.montana.hud.KaraokeTiming;
import dev.montana.cosmetics.EmoteTimeline;
import dev.montana.util.LicenseClock;
import java.util.*;
public class RevisionSelfTest {
 static int count;
 static void check(boolean v,String message){if(!v)throw new AssertionError(message);count++;}
 public static void main(String[] args){
  String line="one two three four five";
  check(LyricChunks.select(line,1,0,10,0).equals("one"),"first word");
  check(LyricChunks.select(line,1,0,10,9.9).equals("five"),"last word");
  check(LyricChunks.select(line,2,0,9,0).equals("one two"),"first pair");
  check(LyricChunks.select(line,2,0,9,3.1).equals("three four"),"second pair");
  check(LyricChunks.select(line,2,0,9,8.9).equals("five"),"odd pair");
  check(LyricChunks.select("  привет   мир  ",2,0,10,1).equals("привет мир"),"unicode and whitespace");
  check(LyricChunks.select(null,1,0,1,0).isEmpty(),"null");
  check(LyricChunks.select(line,0,0,10,3).equals(line),"full line mode");
  check(LyricChunks.select(line,1,2,2,2).equals(line),"invalid interval");
  check(LyricChunks.select(line,1,0,10,-50).equals("one"),"negative position");
  check(LyricChunks.select(line,1,0,10,100).equals("five"),"end clamp");
  Set<Integer> poses=new HashSet<>();
  for(String name:new String[]{"Волна","Шаффл","Робот","Победа","Поклон","Разминка","Даб","Дирижёр"}){
   poses.add(Arrays.hashCode(EmoteTimeline.sample(name,1.13,8,1)));
   for(int i=0;i<=800;i++){
    float[] p=EmoteTimeline.sample(name,i/100.,8,1);
    check(p.length==18,"pose size");
    for(float a:p)check(Float.isFinite(a)&&Math.abs(a)<=3.14,"safe pose");
    if(i==0||i==800)for(float a:p)check(a==0,"neutral endpoints");
   }
  }
  check(poses.size()==8,"distinct animations");
  for(int n:new int[]{1,2})for(double p=0;p<10;p+=.01){String s=LyricChunks.select(line,n,0,10,p);check(s.split("\\s+").length<=n,"bounded chunk size");}
  long previous=LicenseClock.now();for(int i=0;i<1000;i++){long t=LicenseClock.now();check(t>=previous,"monotonic license clock");previous=t;}
  check(KaraokeTiming.estimate(line,0,10,11)==-1,"word highlight range");
  System.out.println("PASS revision checks="+count);
 }
}
