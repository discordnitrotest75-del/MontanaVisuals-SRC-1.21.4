package dev.montana.util;
import java.net.URI;
import java.util.Locale;
/** Local validation only: Discord, not the mod, fetches any explicitly configured URL. */
public final class DiscordArtwork {
 public static String normalize(String input){
  if(input==null)return "";String s=input.trim();if(s.isEmpty()||s.length()>300)return "";
  if(s.regionMatches(true,0,"https://",0,8))try{URI u=URI.create(s);return u.getHost()!=null&&u.getUserInfo()==null&&u.getFragment()==null?s:"";}catch(IllegalArgumentException e){return "";}
  return s.matches("[A-Za-z0-9_-]{1,256}")?s.toLowerCase(Locale.ROOT):"";
 }
 private DiscordArtwork(){}
}
