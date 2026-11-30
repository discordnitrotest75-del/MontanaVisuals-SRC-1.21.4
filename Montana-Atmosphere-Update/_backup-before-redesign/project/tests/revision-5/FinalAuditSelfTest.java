import dev.montana.fx.RenderSafety;
import dev.montana.fx.CurrencyMesh;
import dev.montana.cosmetics.EmoteTimeline;
import dev.montana.util.ConfigCodec;
import dev.montana.util.FailureThrottle;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.Deflater;
public class FinalAuditSelfTest {
 static int checks;static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
 static void rejects(String value,String name){boolean rejected=false;try{ConfigCodec.decode(value);}catch(Exception expected){rejected=true;}check(rejected,name);}
 public static void main(String[] args)throws Exception{
  check(RenderSafety.delta(Float.NaN)==0,"NaN delta");check(RenderSafety.delta(Float.POSITIVE_INFINITY)==0,"infinite delta");check(RenderSafety.delta(-1)==0,"negative delta");check(RenderSafety.delta(2)==.1f,"bounded hitch");
  check(RenderSafety.follow(Float.NaN,1,10,1,.016f)==1,"nonfinite start recovery");check(RenderSafety.follow(1,Float.NaN,10,1,.016f)==1,"nonfinite target recovery");check(Float.isFinite(RenderSafety.follow(-Float.MAX_VALUE,Float.MAX_VALUE,10,1,.1f)),"no finite-input interpolation overflow");
  for(int fps:new int[]{30,60,120,240}){float v=0;for(int i=0;i<fps;i++)v=RenderSafety.follow(v,10,3,1,1f/fps);check(Math.abs(v-(10-10*Math.exp(-3)))<.001,"frame-rate independent follow");}
  check(!RenderSafety.sphere(0,0,-5,1,0,0,1,100),"behind-camera culling");check(RenderSafety.sphere(0,0,-.5,1,0,0,1,100),"large sprite crossing near plane retained");check(!RenderSafety.sphere(0,0,120,1,0,0,1,100),"distant culling");check(!RenderSafety.sphere(Double.NaN,0,1,1,0,0,1,100),"invalid vertex culling");
  for(int count=1;count<4096;count+=7)for(float scale:new float[]{Float.NaN,-1,.25f,.65f,1,2}){int cap=RenderSafety.capacity(count,scale);check(cap>=1&&cap<=count,"bounded particle capacity");}
  FailureThrottle failures=new FailureThrottle(16,500);check(failures.allow("render",0),"first error logged");check(!failures.allow("render",1),"error spam suppressed");check(failures.allow("render",500),"later diagnostic retained");for(int i=0;i<100;i++)failures.allow("module"+i,1000);check(failures.size()==16,"bounded diagnostic map");
  double[] rotation=new double[9];for(int i=0;i<100;i++){CurrencyMesh.rotation(i*.1,i*.2,-i*.3,rotation);check(Arrays.equals(rotation,CurrencyMesh.rotation(i*.1,i*.2,-i*.3)),"reused currency matrix matches wrapper");}
  float[] pose=new float[18];for(String name:new String[]{"Волна","Шаффл","Робот","Победа","Поклон","Разминка","Даб","Дирижёр"})for(int i=0;i<100;i++){float[] expected=EmoteTimeline.sample(name,i*.05,8,1);check(EmoteTimeline.sampleInto(name,i*.05,8,1,pose)==pose,"reused emote storage");check(Arrays.equals(pose,expected),"pose unchanged by reuse");}
  EmoteTimeline.sampleInto(null,1,8,1,pose);for(float v:pose)check(v==0,"invalid dance neutral");
  String json="{\"modules\":{},\"name\":\"привет мир\",\"path\":\"a b\"}";
  check(ConfigCodec.decode(json).equals(json),"raw JSON string whitespace preserved");check(ConfigCodec.decode(ConfigCodec.encode(json)).equals(json),"MV2 UTF-8 roundtrip");check(ConfigCodec.decode("MV1:"+Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8))).equals(json),"MV1 compatibility");
  rejects("[".repeat(65)+"0"+"]".repeat(65),"excessive nesting rejected");
  check(RenderSafety.bounded(Float.NaN,1,0,4)==1,"invalid HUD/color values fall back");
  check(RenderSafety.bounded(100,1,0,4)==4,"HUD/color bounds enforced");
  rejects("MV2-bad!","invalid base64");String encoded=ConfigCodec.encode(json);rejects(encoded.substring(0,encoded.length()-3),"truncated deflate rejected");rejects("x".repeat(ConfigCodec.MAX_CODE+1),"oversized input bounded");
  byte[] bomb="x".repeat(ConfigCodec.MAX_RAW+1).getBytes(StandardCharsets.UTF_8);Deflater deflater=new Deflater(9,true);deflater.setInput(bomb);deflater.finish();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[8192];while(!deflater.finished()){int n=deflater.deflate(buffer);out.write(buffer,0,n);}deflater.end();rejects("MV2-"+Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray()),"decompression expansion bounded");
  Path directory=Files.createTempDirectory("montana-codec-test-");Path small=directory.resolve("fixture.json");try{Files.writeString(small,"12345");check(ConfigCodec.read(small,5).equals("12345"),"bounded file read");boolean blocked=false;try{ConfigCodec.read(small,4);}catch(java.io.IOException e){blocked=true;}check(blocked,"oversized file rejected");}finally{Files.deleteIfExists(small);Files.deleteIfExists(directory);}
  for(String reserved:new String[]{"CON","aux","NUL","COM1","LPT9"})check(ConfigCodec.filename(reserved).startsWith("_"),"Windows reserved filename guarded");check(ConfigCodec.filename(null).equals("config"),"null filename");check(!ConfigCodec.filename("../../path").contains("/"),"no filename traversal");check(ConfigCodec.filename("я".repeat(300)).length()==60,"bounded Unicode filename");
  System.out.println("PASS final audit checks="+checks+"; config bounds, render math, pooled poses, bounded diagnostics");
 }
}
