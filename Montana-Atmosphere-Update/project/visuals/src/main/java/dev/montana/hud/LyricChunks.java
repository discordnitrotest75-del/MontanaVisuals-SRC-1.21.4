package dev.montana.hud;
/** Bounded line-to-word-group selection; synchronized LRC lines provide estimated word timing only. */
public final class LyricChunks {
 private LyricChunks(){}
 public static String select(String line,int words,double start,double end,double position){
  if(line==null||line.isBlank()||words<=0||!Double.isFinite(start)||!Double.isFinite(end)||!Double.isFinite(position)||end<=start)return line==null?"":line;
  String[] all=line.trim().split("\\s+");int groups=(all.length+words-1)/words;
  double t=Math.max(0,Math.min(.999999,(position-start)/(end-start)));int first=Math.min(groups-1,(int)(t*groups))*words;
  return String.join(" ",java.util.Arrays.copyOfRange(all,first,Math.min(all.length,first+words)));
 }
}
