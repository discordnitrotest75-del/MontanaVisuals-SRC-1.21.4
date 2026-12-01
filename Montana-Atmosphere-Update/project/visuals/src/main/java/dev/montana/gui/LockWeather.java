package dev.montana.gui;
import com.google.gson.*;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.Locale;
/** Explicit city only; no IP-based location. Network work never blocks the render thread. Texts follow the menu language. */
final class LockWeather {
 private enum State{LOADING,OK,NOT_FOUND,ERROR}
 private record Result(State state,String place,int temp,int code){}
 private static volatile String key="";private static volatile Result result=new Result(State.LOADING,"",0,0);private static volatile long next;private static volatile int seq;
 private LockWeather(){}
 /** Full line: "City, Country · +3° · cloudy" or a hint/status. */
 static String display(String city){
  Result r=fetch(city);if(r==null)return MenuText.t("w.set");
  return switch(r.state()){case LOADING->MenuText.t("w.loading");case NOT_FOUND->MenuText.t("w.notfound");case ERROR->MenuText.t("w.error");
   case OK->r.place()+"  ·  "+temp(r)+"  ·  "+MenuText.t("w."+kind(r.code()));};
 }
 /** Short form for the island, e.g. "+3°", or "" when there is no data. */
 static String brief(String city){Result r=fetch(city);return r!=null&&r.state()==State.OK?temp(r):"";}
 /** Icon name for the current weather. */
 static String icon(String city){Result r=fetch(city);if(r==null||r.state()!=State.OK)return "cloud";int k=kind(r.code());return k==0?"sun":k==3?"cloud-rain":k==4?"snowflake":k==5?"zap":"cloud";}
 private static Result fetch(String city){
  city=city==null?"":city.trim();if(city.isEmpty())return null;
  if(!city.equals(key)||System.currentTimeMillis()>next)request(city);
  return result;
 }
 private static String temp(Result r){return String.format(Locale.ROOT,"%+d°",r.temp());}
 private static synchronized void request(String city){
  if(city.equals(key)&&System.currentTimeMillis()<next)return;
  key=city;result=new Result(State.LOADING,"",0,0);next=System.currentTimeMillis()+15*60_000L;int request=++seq;String lang=MenuText.code().equals("JP")?"ja":MenuText.code().toLowerCase(Locale.ROOT);
  Thread worker=new Thread(()->{Result out;try{
   String[] query=city.split(",",2);String name=query[0].trim();
   name=switch(name.toLowerCase(Locale.ROOT)){case "вена","vienna","wien"->"Wien";case "москва"->"Moscow";case "санкт-петербург","питер"->"Saint Petersburg";case "прага"->"Prague";case "мюнхен"->"Munich";default->name;};
   String region=query.length>1?query[1].trim().toUpperCase(Locale.ROOT):"";
   String suffix=region.matches("[A-Z]{2}")?"&countryCode="+region:"";
   JsonObject geo=get("https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(name,StandardCharsets.UTF_8)+"&count=5&language="+lang+"&format=json"+suffix);
   JsonArray results=geo.has("results")?geo.getAsJsonArray("results"):null;
   if(results==null||results.isEmpty())out=new Result(State.NOT_FOUND,"",0,0);
   else {JsonObject place=results.get(0).getAsJsonObject();double lat=place.get("latitude").getAsDouble(),lon=place.get("longitude").getAsDouble();
    JsonObject weather=get("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,weather_code&timezone=auto");
    JsonObject current=weather.getAsJsonObject("current");int code=current.get("weather_code").getAsInt(),temp=(int)Math.round(current.get("temperature_2m").getAsDouble());
    String country=place.has("country")?", "+place.get("country").getAsString():"";
    out=new Result(State.OK,place.get("name").getAsString()+country,temp,code);
   }
  }catch(Exception ex){out=new Result(State.ERROR,"",0,0);}
  if(request==seq){result=out;if(out.state()!=State.OK)next=System.currentTimeMillis()+30_000L;}},"Montana-weather");worker.setDaemon(true);worker.start();
 }
 static synchronized void invalidate(){key="";next=0;seq++;result=new Result(State.LOADING,"",0,0);}
 private static JsonObject get(String url)throws Exception{HttpURLConnection c=(HttpURLConnection)new URI(url).toURL().openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(5000);c.setRequestProperty("User-Agent","MontanaVisuals/0.8.11");try(InputStream in=c.getInputStream()){return JsonParser.parseString(new String(in.readNBytes(128_000),StandardCharsets.UTF_8)).getAsJsonObject();}finally{c.disconnect();}}
 /** 0 clear, 1 cloudy, 2 fog, 3 rain, 4 snow, 5 thunderstorm, 6 partly cloudy (WMO weather codes). */
 private static int kind(int c){if(c==0)return 0;if(c<=3)return 1;if(c<=48)return 2;if(c<=67||c>=80&&c<=82)return 3;if(c<=77||c==85||c==86)return 4;if(c>=95)return 5;return 6;}
}
