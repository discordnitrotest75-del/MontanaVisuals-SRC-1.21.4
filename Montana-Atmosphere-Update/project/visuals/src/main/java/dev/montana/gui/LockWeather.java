package dev.montana.gui;
import com.google.gson.*;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.util.Locale;
/** Explicit city only; no IP-based location. Network work never blocks the render thread. */
final class LockWeather {
 private static volatile String key="",text="";private static volatile long next;private static volatile int seq;
 private LockWeather(){}
 static String display(String city){
  city=city==null?"":city.trim();if(city.isEmpty())return "Погода · нажмите, чтобы указать город";
  if(!city.equals(key)||System.currentTimeMillis()>next)request(city);
  return text;
 }
 private static synchronized void request(String city){
  if(city.equals(key)&&System.currentTimeMillis()<next)return;
  key=city;text="Погода · загрузка...";next=System.currentTimeMillis()+15*60_000L;int request=++seq;
  Thread worker=new Thread(()->{String out;try{
   String[] query=city.split(",",2);String name=query[0].trim();
   name=switch(name.toLowerCase(Locale.ROOT)){case "вена","vienna","wien"->"Wien";case "москва"->"Moscow";case "санкт-петербург","питер"->"Saint Petersburg";case "прага"->"Prague";case "мюнхен"->"Munich";default->name;};
   String region=query.length>1?query[1].trim().toUpperCase(Locale.ROOT):"";
   String suffix=region.matches("[A-Z]{2}")?"&countryCode="+region:"";
   JsonObject geo=get("https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(name,StandardCharsets.UTF_8)+"&count=5&language=ru&format=json"+suffix);
   JsonArray results=geo.has("results")?geo.getAsJsonArray("results"):null;
   if(results==null||results.isEmpty())out="Город не найден · нажмите, чтобы изменить";
   else {JsonObject place=results.get(0).getAsJsonObject();double lat=place.get("latitude").getAsDouble(),lon=place.get("longitude").getAsDouble();
    JsonObject weather=get("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,weather_code&timezone=auto");
    JsonObject current=weather.getAsJsonObject("current");int code=current.get("weather_code").getAsInt(),temp=(int)Math.round(current.get("temperature_2m").getAsDouble());
    String country=place.has("country")?", "+place.get("country").getAsString():"";
    out=place.get("name").getAsString()+country+"  ·  "+String.format(Locale.ROOT,"%+d°",temp)+"  ·  "+describe(code);
   }
  }catch(Exception ex){out="Погода недоступна · нажмите для повтора";}
  if(request==seq){text=out;if(out.startsWith("Погода недоступна")||out.startsWith("Город не найден"))next=System.currentTimeMillis()+30_000L;}},"Montana-weather");worker.setDaemon(true);worker.start();
 }
 static synchronized void invalidate(){key="";next=0;seq++;text="";}
 private static JsonObject get(String url)throws Exception{HttpURLConnection c=(HttpURLConnection)new URI(url).toURL().openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(7000);c.setReadTimeout(5000);c.setRequestProperty("User-Agent","MontanaVisuals/0.8.11");try(InputStream in=c.getInputStream()){return JsonParser.parseString(new String(in.readNBytes(128_000),StandardCharsets.UTF_8)).getAsJsonObject();}finally{c.disconnect();}}
 private static String describe(int c){if(c==0)return "ясно";if(c<=3)return "облачно";if(c<=48)return "туман";if(c<=67||c>=80&&c<=82)return "дождь";if(c<=77||c==85||c==86)return "снег";if(c>=95)return "гроза";return "переменная облачность";}
}
