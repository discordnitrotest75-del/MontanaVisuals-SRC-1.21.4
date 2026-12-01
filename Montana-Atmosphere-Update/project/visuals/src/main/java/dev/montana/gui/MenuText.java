package dev.montana.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.montana.Montana;
import dev.montana.modules.ThemeModule;
import dev.montana.render.Font;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Texts, date/time formats and fonts of the welcome screens in the menu language; the table is assets/montana/menu/lang.json. */
public final class MenuText {
 private static final Map<String,String[]> T=new HashMap<>();
 static String[] CODES={"RU","EN"},NAMES=CODES,HELLO={"Привет","Hello"};
 private static String[] dates={"EEEE, d MMMM","EEEE, MMMM d"};private static Locale[] locales={Locale.forLanguageTag("ru"),Locale.ENGLISH};
 private MenuText(){}
 static{
  try(var in=MenuText.class.getResourceAsStream("/assets/montana/menu/lang.json")){
   JsonObject o=JsonParser.parseReader(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
   CODES=strings(o,"codes");NAMES=strings(o,"names");HELLO=strings(o,"hello");dates=strings(o,"date");
   String[] tags=strings(o,"locale");locales=new Locale[tags.length];for(int i=0;i<tags.length;i++)locales[i]=Locale.forLanguageTag(tags[i]);
   JsonObject t=o.getAsJsonObject("texts");for(String k:t.keySet())T.put(k,strings(t,k));
  }catch(Exception e){Montana.LOG.error("Menu texts",e);}
 }
 private static String[] strings(JsonObject o,String key){var a=o.getAsJsonArray(key);String[] s=new String[a.size()];for(int i=0;i<s.length;i++)s[i]=a.get(i).getAsString();return s;}
 /** Index into CODES; follows ThemeModule.menuLanguage by name so the mode list and the table can never drift apart. */
 static int lang(){
  var t=ThemeModule.I;if(t==null)return 0;String code=t.menuLanguage.get();
  for(int i=0;i<CODES.length;i++)if(CODES[i].equals(code))return i;return 1;
 }
 public static String t(String key){String[] v=T.get(key);if(v==null)return key;int i=lang();return i<v.length?v[i]:v[1];}
 static String code(){return CODES[lang()];}
 static Locale locale(){return locales[Math.min(lang(),locales.length-1)];}
 public static ZonedDateTime now(){
  var t=ThemeModule.I;
  if(t==null||t.timeZone.index()==0)return ZonedDateTime.now();
  return ZonedDateTime.now(ZoneId.from(ZoneOffset.ofHours(t.timeZone.index()-13)));
 }
 public static String clock(ZonedDateTime now){
  boolean h24=ThemeModule.I==null||ThemeModule.I.clock24.on();
  return now.format(DateTimeFormatter.ofPattern(h24?"HH:mm":"h:mm",Locale.ROOT))+(h24?"":now.getHour()<12?" AM":" PM");
 }
 static String date(ZonedDateTime now){String d=now.format(DateTimeFormatter.ofPattern(dates[Math.min(lang(),dates.length-1)],locale()));return d.substring(0,1).toUpperCase(locale())+d.substring(1);}
 static String zoneName(int index){return index==0?t("time.system"):"UTC"+(index==13?"":String.format(Locale.ROOT,"%+d",index-13));}
 static Font font(String name){return switch(name){
  case "Inter"->Font.MEDIUM;case "Inter Semibold"->Font.SEMIBOLD;case "Inter Bold"->Font.BOLD;
  case "Unbounded"->Font.UNBOUNDED;case "Caveat"->Font.CAVEAT;case "Pacifico"->Font.PACIFICO;case "Pixel"->Font.PIXEL;case "Mono"->Font.MONO;
  default->Font.ROUNDED;};}
}
