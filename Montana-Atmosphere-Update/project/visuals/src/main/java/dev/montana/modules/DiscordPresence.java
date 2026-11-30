package dev.montana.modules;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.montana.core.*;
import dev.montana.core.Module;
import java.io.*;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/** Optional, local desktop Discord IPC. No credentials, server address or player name are sent. */
public final class DiscordPresence extends Module {
 private static final String DEFAULT_APP_ID="1569102098740682762";
 private volatile long generation;
 private volatile Link active;
 private Settings running, pending;
 private long pendingSince;
 private volatile String lastReport="";
 private record Settings(String id,String image,boolean timer){}
 private Settings snapshot(){return new Settings(DEFAULT_APP_ID,"montana_logo",true);}
 public DiscordPresence(){super("Discord Presence","Показывает Montana Visuals в настольном Discord",Category.UTILITIES,"activity");}
 private void report(String message){if(!message.equals(lastReport)){lastReport=message;dev.montana.Montana.LOG.info("Discord Presence: {}",message);}}
 @Override public synchronized void onEnable(){
  long token=++generation;running=snapshot();pending=running;pendingSince=0;Settings settings=running;
  Thread t=new Thread(()->run(token,settings),"Montana-discord-presence");t.setDaemon(true);t.start();
 }
 @Override public synchronized void onDisable(){generation++;Link l=active;active=null;if(l!=null){Thread closer=new Thread(()->{try{l.close();}catch(Exception ignored){}},"Montana-discord-close");closer.setDaemon(true);closer.start();}}
 @Override public void onTick(){
  Settings now=snapshot();
  if(!now.equals(pending)){pending=now;pendingSince=System.nanoTime();return;}
  if(!now.equals(running)&&pendingSince!=0&&System.nanoTime()-pendingSince>1_000_000_000L){onDisable();onEnable();}
 }
 private void run(long token,Settings settings){long started=System.currentTimeMillis()/1000;
  while(token==generation){String id=settings.id();if(!id.matches("[0-9]{15,22}")){report("Ошибка встроенного Application ID; сообщите автору Montana");pause();continue;}
   Link link=null;
   try{link=connect();if(link==null){report("Не найден запущенный настольный Discord; повторная попытка через 8 секунд");pause();continue;}synchronized(this){if(token!=generation){link.close();return;}active=link;}
    JsonObject hello=new JsonObject();hello.addProperty("v",1);hello.addProperty("client_id",id);link.send(0,hello.toString());
    Frame ready=link.read();JsonObject helloReply=JsonParser.parseString(ready.json).getAsJsonObject();
    if(ready.op!=1||!helloReply.has("evt")||!"READY".equals(helloReply.get("evt").getAsString()))throw new IOException("Discord IPC handshake failed");
    JsonObject activity=new JsonObject();activity.addProperty("details","Montana Visuals");activity.addProperty("state","Minecraft 1.21.4");
    if(settings.timer()){JsonObject timestamps=new JsonObject();timestamps.addProperty("start",started);activity.add("timestamps",timestamps);}
    String logo=settings.image();if(!logo.isEmpty()){JsonObject assets=new JsonObject();assets.addProperty("large_image",logo);assets.addProperty("large_text","Montana Visuals");activity.add("assets",assets);}
    JsonObject args=new JsonObject();args.addProperty("pid",ProcessHandle.current().pid());args.add("activity",activity);
    JsonObject request=new JsonObject();request.addProperty("cmd","SET_ACTIVITY");request.add("args",args);request.addProperty("nonce",UUID.randomUUID().toString());link.send(1,request.toString());
    report("Подключён к Discord; отправлен запрос активности");
    if(settings.image().isEmpty())report("Изображение не задано: Discord использует значок приложения. Загрузите иконку в Developer Portal");
    else if(settings.image().equals("montana_logo"))report("Для значка нужен asset montana_logo в Rich Presence приложения "+id+"; готовый PNG находится в Discord-Assets");
    while(token==generation){Frame f=link.read();if(f.op==2)break;if(f.op==3){link.send(4,f.json);continue;}if(f.op==1){JsonObject response=JsonParser.parseString(f.json).getAsJsonObject();if(response.has("evt")&&!response.get("evt").isJsonNull()&&"ERROR".equals(response.get("evt").getAsString()))report("Discord отклонил запрос активности; проверьте Application ID и настройки приложения");}}
   }catch(Exception ex){if(token==generation)report("Ошибка подключения к Discord ("+ex.getClass().getSimpleName()+"); повторная попытка через 8 секунд");}finally{if(link!=null)try{link.close();}catch(Exception ignored){}synchronized(this){if(active==link)active=null;}}
   if(token==generation)pause();
  }
 }
 private static void pause(){try{Thread.sleep(8000);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}}
 private static Link connect(){
  boolean windows=System.getProperty("os.name","").toLowerCase(Locale.ROOT).contains("win");
  if(windows){for(int i=0;i<10;i++)try{return new PipeLink(new RandomAccessFile("\\\\.\\pipe\\discord-ipc-"+i,"rw"));}catch(IOException ignored){}return null;}
  String[] roots={System.getenv("XDG_RUNTIME_DIR"),System.getenv("TMPDIR"),System.getenv("TMP"),System.getenv("TEMP"),"/tmp"};
  for(String root:roots){if(root==null||root.isBlank())continue;for(int i=0;i<10;i++){SocketChannel c=null;try{c=SocketChannel.open(StandardProtocolFamily.UNIX);c.connect(UnixDomainSocketAddress.of(Path.of(root,"discord-ipc-"+i)));return new SocketLink(c);}catch(Exception ignored){if(c!=null)try{c.close();}catch(IOException ignored2){}}}}return null;
 }
 private record Frame(int op,String json){}
 private abstract static class Link implements Closeable{
  abstract void readFully(byte[] b)throws IOException;abstract void writeAll(byte[] b)throws IOException;
  synchronized void send(int opcode,String text)throws IOException{byte[] body=text.getBytes(StandardCharsets.UTF_8);byte[] header=ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(opcode).putInt(body.length).array();writeAll(header);writeAll(body);}
  Frame read()throws IOException{byte[] h=new byte[8];readFully(h);ByteBuffer b=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);int op=b.getInt(),size=b.getInt();if(size<0||size>65536)throw new IOException("Invalid IPC frame");byte[] body=new byte[size];readFully(body);return new Frame(op,new String(body,StandardCharsets.UTF_8));}
 }
 private static final class PipeLink extends Link{private final RandomAccessFile p;PipeLink(RandomAccessFile p){this.p=p;}void readFully(byte[] b)throws IOException{p.readFully(b);}void writeAll(byte[] b)throws IOException{p.write(b);}public void close()throws IOException{p.close();}}
 private static final class SocketLink extends Link{private final SocketChannel c;SocketLink(SocketChannel c){this.c=c;}void readFully(byte[] a)throws IOException{ByteBuffer b=ByteBuffer.wrap(a);while(b.hasRemaining())if(c.read(b)<0)throw new EOFException();}void writeAll(byte[] a)throws IOException{ByteBuffer b=ByteBuffer.wrap(a);while(b.hasRemaining())c.write(b);}public void close()throws IOException{c.close();}}
}
