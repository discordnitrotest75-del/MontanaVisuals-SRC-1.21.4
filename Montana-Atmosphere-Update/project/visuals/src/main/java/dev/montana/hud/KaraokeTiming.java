package dev.montana.hud;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/** LRCLIB only supplies line times; weighted interpolation is an estimate, not word timing. */
public final class KaraokeTiming {
 private static final Pattern WORD=Pattern.compile("\\S+");
 private KaraokeTiming(){}
 public static int estimate(String line,double start,double end,double now){
  if(line==null||!Double.isFinite(start)||!Double.isFinite(end)||!Double.isFinite(now)||end<=start||now<start||now>=end)return -1;
  Matcher m=WORD.matcher(line);int total=0,count=0;while(m.find()){total+=Math.max(1,line.codePointCount(m.start(),m.end()));count++;}
  if(count==0)return -1;double target=(now-start)/(end-start)*total;int sum=0,index=0;m.reset();
  while(m.find()){sum+=Math.max(1,line.codePointCount(m.start(),m.end()));if(target<sum)return index;index++;}return count-1;
 }
}
