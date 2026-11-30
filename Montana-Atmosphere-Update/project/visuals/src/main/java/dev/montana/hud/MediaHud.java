package dev.montana.hud;

import com.google.gson.*;
import dev.montana.core.*;

import dev.montana.render.*;
import dev.montana.Montana;
import net.minecraft.client.MinecraftClient;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Windows system media session. No account credentials; lyrics are fetched only while enabled. */
public final class MediaHud extends HudModule {
 private final BoolSetting lyrics=bool("Текст через LRCLIB (интернет)",true),world=bool("Текст в мире",true);
 private final NumberSetting lyricSize=num("Размер текста в мире",12,52,1,30), lyricDistance=num("Расстояние до текста",2,16,.5,4), lyricHeight=num("Высота текста",-3,5,.1,.7);
 private final ModeSetting chunkMode=mode("Слов за раз","Строка","Строка","1 слово","2 слова");
 private final ModeSetting lyricAnchor=mode("Размещение строк","Каждая строка","Каждая строка","На месте","Перед игроком");
 private final NumberSetting syncAdjust=num("Синхронизация текста (раньше +)",-5,5,.1,0).suffix("с");
 private final NumberSetting lyricSpread=num("Разброс строк в стороны",0,4,.1,1.2),lyricSpreadY=num("Разброс строк по высоте",0,2,.1,.45);
 private final ModeSetting lyricEffect=mode("Эффект текста","Свечение","Без эффекта","Свечение","Волна","Частицы","Свечение + частицы","Пульсация");
 private final ModeSetting lyricShader=mode("Шейдер текста","Нет","Нет","Радуга","Галактика","Неон","Вода");
 private final NumberSetting lyricShaderStrength=num("Сила шейдера текста",0,1,.05,.8);
 private final BoolSetting wordHighlight=bool("Подсветка слов (приблизительно)",true);
 private final NumberSetting wordBrightness=num("Яркость подсветки слова",0,1,.05,.75);
 private final BoolSetting mixedWords=bool("Разный размер слов",true), mixedWordColors=bool("Разные цвета слов",false);
 private final ModeSetting wordMotion=mode("Анимация слов","Парение","Без движения","Парение","Волна","Пульсация");
 private final NumberSetting wordMotionStrength=num("Сила движения слов",0,.5,.05,.15);
 private final NumberSetting wordSizeVariation=num("Разница размеров слов",0,.6,.05,.3),wordHeightVariation=num("Разброс слов по высоте",0,.6,.05,.2),wordStagger=num("Задержка появления слов",0,1,.05,.35);
 private final ModeSetting lyricEnter=mode("Появление строки","Плавный подъём","Плавный подъём","Проявление","Масштаб","Слева","Справа","Краска","Чернила","Слева направо","Сверху вниз","По буквам","Растворение","Из центра","Волна краски","Пятна краски","Световой мазок","Упругость","Волна букв");
 private final ModeSetting lyricExit=mode("Исчезновение строки","Плавный подъём","Плавный подъём","Затухание","Масштаб","Слева","Справа","Краска","Чернила","Слева направо","Сверху вниз","По буквам","Растворение","Из центра","Волна краски","Пятна краски","Световой мазок","Упругость","Волна букв");
 private final ModeSetting lyricIdle=mode("Движение строки","Без движения","Без движения","Парение","Пульсация");
 private final BoolSetting lyricPanel=bool("Подложка текста",false), lyricGradient=bool("Градиент текста",false);
 private final ColorSetting lyricColor=color("Цвет текста в мире",ColorSetting.Mode.CUSTOM,0xffe8ccff), lyricColor2=color("Второй цвет текста",ColorSetting.Mode.CUSTOM,0xffb573ff);
 private final NumberSetting lyricOffset=num("Смещение текста в сторону",-5,5,.1,0), lyricOpacity=num("Прозрачность текста",.1,1,.05,1), lyricGlow=num("Сила свечения",0,1,.05,.6), lyricSpeed=num("Скорость эффекта",.1,3,.1,1), lyricTransition=num("Длительность смены строки",.1,2,.05,.4).suffix("с");
 private final ButtonSetting relocate=button("Переместить текст сюда",()->anchorKey=""), retry=button("Повторить поиск текста",()->{this.requestSeq++;LYRIC_CACHE.remove(this.requested);requested="";lyricsKey="";requestFailed=false;plainOnly=false;});
 private String shownLine="", previousLine=""; private int shownLineIndex=-1; private long changedAt;
 private static final ThreadPoolExecutor LYRIC_EXECUTOR=new ThreadPoolExecutor(4,4,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(16),r->{Thread t=new Thread(r,"Montana-lyric-http");t.setDaemon(true);return t;});
 private static final Map<String,List<Line>> LYRIC_CACHE=Collections.synchronizedMap(new LinkedHashMap<String,List<Line>>(32,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,List<Line>> e){return size()>32;}});
 private static final Pattern WORD_PATTERN=Pattern.compile("\\S+");
 private record Line(double at,String text){}
 private record Track(String title,String artist,double position,double duration,boolean playing,long sampled){}
 private volatile Track track; private volatile List<Line> lines=List.of(); private volatile String lyricsKey="";
 private volatile Process process; private volatile Path commandDir; private volatile int generation,requestSeq; private volatile String requested=""; private volatile boolean requestFailed,plainOnly; private volatile String mediaError="", seekStatus=""; private volatile long seekStatusAt; private volatile long requestAt; private String anchorKey=""; private String clockKey=""; private double lastReportedPosition=Double.NaN; private Object anchorWorld; private double ax,ay,az,dx,dy,dz,scatterSide,scatterY,previousX,previousY,previousZ;
 public MediaHud(){super("Media Player","Windows: Spotify, SoundCloud и браузер через системную медиасессию; для текста название и исполнитель отправляются в LRCLIB.","music",.37f,.72f);w=210;h=70;syncAdjust.visibleIf(lyrics::on);lyricSize.visibleIf(world::on);lyricColor.visibleIf(world::on);lyricDistance.visibleIf(world::on);lyricHeight.visibleIf(world::on);lyricPanel.visibleIf(world::on);lyricAnchor.visibleIf(world::on);lyricEffect.visibleIf(world::on);lyricGradient.visibleIf(world::on);lyricColor2.visibleIf(()->world.on()&&(lyricGradient.on()||mixedWordColors.on()));mixedWords.visibleIf(world::on);mixedWordColors.visibleIf(()->world.on()&&mixedWords.on());wordMotion.visibleIf(()->world.on()&&mixedWords.on());wordMotionStrength.visibleIf(()->world.on()&&mixedWords.on()&&!wordMotion.is("Без движения"));wordSizeVariation.visibleIf(()->world.on()&&mixedWords.on());wordHeightVariation.visibleIf(()->world.on()&&mixedWords.on());wordStagger.visibleIf(()->world.on()&&mixedWords.on());lyricOffset.visibleIf(world::on);lyricOpacity.visibleIf(world::on);lyricGlow.visibleIf(()->world.on()&&(lyricEffect.is("Свечение")||lyricEffect.is("Свечение + частицы")||lyricEffect.is("Пульсация")));lyricSpeed.visibleIf(world::on);lyricTransition.visibleIf(world::on);lyricShader.visibleIf(world::on);wordHighlight.visibleIf(world::on);wordBrightness.visibleIf(()->world.on()&&wordHighlight.on());lyricShaderStrength.visibleIf(()->world.on()&&!lyricShader.is("Нет"));lyricEnter.visibleIf(world::on);lyricExit.visibleIf(world::on);lyricIdle.visibleIf(world::on);lyricSpread.visibleIf(()->world.on()&&lyricAnchor.is("Каждая строка"));lyricSpreadY.visibleIf(()->world.on()&&lyricAnchor.is("Каждая строка"));relocate.visibleIf(()->world.on()&&!lyricAnchor.is("Перед игроком"));retry.visibleIf(lyrics::on);}
 public boolean isMusicPlaying(){Track tr=track;return tr!=null&&tr.playing;}
 public record MusicInfo(String title,String artist,double position,double duration) {}
 public MusicInfo musicInfo(){Track tr=track;if(tr==null||!tr.playing)return null;double pos=Math.max(0,tr.position+Math.min(2,Math.max(0,(System.currentTimeMillis()-tr.sampled)/1000.0)));if(tr.duration>0)pos=Math.min(pos,tr.duration);return new MusicInfo(tr.title,tr.artist,pos,tr.duration);}
 public String lockTitle(){Track tr=track;return tr==null?"Музыка не играет":tr.title;}
 public String lockArtist(){Track tr=track;return tr==null?"Media Player":tr.artist;}
 @Override public void onEnable(){
  int gen=++generation;
  if(!System.getProperty("os.name","").toLowerCase(Locale.ROOT).contains("windows"))return;
  Thread t=new Thread(()->{while(gen==generation){runReader(gen);if(gen!=generation)break;track=null;mediaError="Нет связи с Windows";try{Thread.sleep(5000);}catch(InterruptedException e){Thread.currentThread().interrupt();return;}}},"Montana-media");t.setDaemon(true);t.start();
 }
 @Override public void onDisable(){generation++;requestSeq++;Process p=process;process=null;if(p!=null)p.destroyForcibly();track=null;lines=List.of();requested="";lyricsKey="";shownLine="";previousLine="";anchorKey="";anchorWorld=null;}
 private void runReader(int gen){Path temp=null,dir=null;
  try(InputStream script=MediaHud.class.getResourceAsStream("/assets/montana/media-session.ps1")){
   if(script==null)return; temp=Files.createTempFile("montana-media-", ".ps1");Files.copy(script,temp,StandardCopyOption.REPLACE_EXISTING);
   dir=Files.createTempDirectory("montana-media-control-"); Process p=new ProcessBuilder("powershell.exe","-NoLogo","-NoProfile","-NonInteractive","-ExecutionPolicy","Bypass","-File",temp.toString(),"-CommandDir",dir.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
   process=p;commandDir=dir;if(gen!=generation){p.destroyForcibly();return;}
   try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream(),StandardCharsets.UTF_8))){String s;while(gen==generation&&(s=r.readLine())!=null){
    if(s.length()>8192)continue;try{JsonObject j=JsonParser.parseString(s).getAsJsonObject();String title=str(j,"title"),artist=str(j,"artist");String seek=str(j,"seek");if(!seek.isBlank()){seekStatus=seek.equals("ok")?"Перемотано":seek.equals("unsupported")?"Перемотка недоступна":"Не удалось перемотать";seekStatusAt=System.currentTimeMillis();if(seek.equals("ok")){clockKey="";lastReportedPosition=Double.NaN;}}String error=str(j,"error");mediaError=error.isBlank()?"":error.equals("media_read")?"Ошибка чтения медиасессии":"Ошибка Windows медиасессии";if(title.isBlank()){track=null;clockKey="";lastReportedPosition=Double.NaN;continue;}mediaError="";
     long now=System.currentTimeMillis();double raw=Math.max(0,num(j,"position")),duration=num(j,"duration");boolean playing=j.has("playing")&&j.get("playing").getAsBoolean();String newKey=title+"\n"+artist;Track prev=track;double pos=raw;
     if(newKey.equals(clockKey)&&prev!=null&&!Double.isNaN(lastReportedPosition)&&Math.abs(raw-lastReportedPosition)<.04){pos=prev.position+(prev.playing?Math.max(0,Math.min(2,(now-prev.sampled)/1000.0)):0);}
     clockKey=newKey;lastReportedPosition=raw;if(duration>0)pos=Math.min(pos,duration);track=new Track(title,artist,pos,duration,playing,now);}catch(Exception ignored){}
   }}finally{p.destroyForcibly();if(process==p){process=null;commandDir=null;}}
  }catch(Exception e){mediaError="Ошибка медиасессии";Montana.LOG.warn("Windows media session unavailable",e);}finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){} if(dir!=null)try{try(var files=Files.list(dir)){files.forEach(f->{try{Files.deleteIfExists(f);}catch(IOException ignored){}});}Files.deleteIfExists(dir);}catch(IOException ignored){}}
 }
 private static String str(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():"";}
 private static double num(JsonObject o,String k){try{return o.has(k)?o.get(k).getAsDouble():0;}catch(Exception e){return 0;}}
 private static String cleanTitle(String s,String artist){
  String v=s.replaceAll("(?i)\\s*(?:\\([^)]*(?:feat|ft\\.|official|audio|video|lyrics|remaster)[^)]*\\)|\\[[^\\]]*(?:feat|ft\\.|official|audio|video|lyrics|remaster)[^\\]]*\\])","")
      .replaceAll("(?i)\\s*-\\s*(?:official|audio|video|lyrics|remaster).*$", "").trim();
  if(!artist.isBlank()&&v.toLowerCase(Locale.ROOT).startsWith(artist.toLowerCase(Locale.ROOT)+" - "))v=v.substring(artist.length()+3).trim();
  return v.isBlank()?s:v;
 }
 private static String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();}
 private static int titleMatch(String wanted,String found){
  String a=normalize(wanted),b=normalize(found);if(a.isEmpty()||b.isEmpty())return 0;
  if(a.equals(b))return 8;if(Math.min(a.length(),b.length())>=4&&(a.contains(b)||b.contains(a)))return 6;
  Set<String> aa=new HashSet<>(Arrays.asList(a.split(" +"))),bb=new HashSet<>(Arrays.asList(b.split(" +")));aa.removeIf(x->x.length()<2);bb.removeIf(x->x.length()<2);
  if(aa.isEmpty()||bb.isEmpty())return 0;int common=0;for(String t:aa)if(bb.contains(t))common++;return 2.0*common/(aa.size()+bb.size())>=.66?4:0;
 }
 private static JsonArray fetchLyrics(String query)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URI("https://lrclib.net/api/search?"+query).toURL().openConnection();
  c.setConnectTimeout(3500);c.setReadTimeout(5000);c.setRequestProperty("User-Agent","MontanaVisuals/0.8.11 (media lyrics)");
  try(InputStream in=c.getInputStream()){return JsonParser.parseString(new String(in.readNBytes(5_000_000),StandardCharsets.UTF_8)).getAsJsonArray();}finally{c.disconnect();}
 }
 private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
 private void requestLyrics(Track tr,String key){requested=key;requestAt=System.currentTimeMillis();requestFailed=false;plainOnly=false;lines=List.of();lyricsKey="";int gen=generation,seq=++requestSeq;
  List<Line> cached=LYRIC_CACHE.get(key);if(cached!=null&&!cached.isEmpty()){lines=cached;lyricsKey=key;return;}
  Thread t=new Thread(()->{try{
   String wanted=cleanTitle(tr.title,tr.artist),artist=tr.artist.replaceAll("(?i)\\s*(?:feat\\.?|ft\\.?|,|&|;).*","").trim();
   String titleOnly=wanted,fromTitle="";int dash=wanted.indexOf(" - ");
   if(dash>0&&dash<wanted.length()-3){fromTitle=wanted.substring(0,dash).trim();titleOnly=wanted.substring(dash+3).trim();}
   LinkedHashSet<String> queries=new LinkedHashSet<>();
   if(!artist.isBlank())queries.add("track_name="+enc(wanted)+"&artist_name="+enc(artist));
   if(!fromTitle.isBlank())queries.add("track_name="+enc(titleOnly)+"&artist_name="+enc(fromTitle));
   queries.add("track_name="+enc(titleOnly));queries.add("q="+enc(titleOnly));
   String lrc="";int best=-1;boolean hasPlain=false,anySuccess=false;Exception lookupError=null;
   CompletionService<JsonArray> completed=new ExecutorCompletionService<>(LYRIC_EXECUTOR);List<Future<JsonArray>> pending=new ArrayList<>();
   try {
    LYRIC_EXECUTOR.purge();for(String query:queries){try{pending.add(completed.submit(()->fetchLyrics(query)));}catch(RejectedExecutionException busy){lookupError=busy;}}
    long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8),candidateDeadline=Long.MAX_VALUE;
    for(int n=0;n<pending.size();n++){
     if(gen!=generation||seq!=requestSeq)return;long wait=Math.min(deadline,candidateDeadline)-System.nanoTime();if(wait<=0)break;
     Future<JsonArray> ready=completed.poll(wait,TimeUnit.NANOSECONDS);if(ready==null)break;
     JsonArray result;try{result=ready.get();anySuccess=true;}catch(Exception e){lookupError=e;continue;}
     for(JsonElement e:result){if(!e.isJsonObject())continue;JsonObject o=e.getAsJsonObject();
      String title=str(o,"trackName"),artistFound=normalize(str(o,"artistName"));int score=Math.max(titleMatch(titleOnly,title),titleMatch(titleOnly,cleanTitle(title,str(o,"artistName"))));
      if(score<4)continue;String anorm=normalize(fromTitle.isBlank()?artist:fromTitle);if(!anorm.isEmpty()&&!artistFound.isEmpty()){if(anorm.equals(artistFound))score+=4;else if(anorm.contains(artistFound)||artistFound.contains(anorm))score+=2;}
      double d=num(o,"duration");if(tr.duration>0&&d>0){double delta=Math.abs(d-tr.duration);if(delta<6)score+=3;else if(delta>45)score-=2;}
      String candidate=str(o,"syncedLyrics");if(candidate.isBlank()){if(!str(o,"plainLyrics").isBlank())hasPlain=true;continue;}
      if(score>best){best=score;lrc=candidate;candidateDeadline=Math.min(candidateDeadline,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(700));}
     }
     if(best>=12)break;
    }
   } finally {for(Future<JsonArray> f:pending)f.cancel(true);LYRIC_EXECUTOR.purge();}
   if(!anySuccess)throw new IOException("Lyrics search unavailable or timed out",lookupError);
   List<Line> parsed=new ArrayList<>();Pattern pat=Pattern.compile("\\[(\\d{1,3}):(\\d{2}(?:\\.\\d+)?)\\]");for(String row:lrc.split("\\R")){Matcher m=pat.matcher(row);List<Double> times=new ArrayList<>();int end=0;while(m.find()){times.add(Integer.parseInt(m.group(1))*60+Double.parseDouble(m.group(2)));end=m.end();}String text=row.substring(end).trim();for(double at:times)parsed.add(new Line(at,text));}parsed.sort(Comparator.comparingDouble(Line::at));
   if(gen==generation&&seq==requestSeq&&key.equals(requested)){lines=List.copyOf(parsed);if(!parsed.isEmpty())LYRIC_CACHE.put(key,lines);plainOnly=hasPlain&&parsed.isEmpty();lyricsKey=key;}
  }catch(Exception e){if(gen==generation&&seq==requestSeq&&key.equals(requested)){requestFailed=true;Montana.LOG.warn("Lyrics lookup failed; will retry",e);}}},"Montana-lyrics");t.setDaemon(true);t.start();
 }
 @Override public void onTick(){updateMedia();}
 private void updateMedia(){
  var mc=MinecraftClient.getInstance();Track tr=track;
  if(tr==null || mc.player==null || mc.world==null){shownLine="";previousLine="";shownLineIndex=-1;anchorKey="";anchorWorld=null;return;}
  String key=tr.title+"\n"+tr.artist;
  if(lyrics.on()&&(!key.equals(requested)||(requestFailed&&System.currentTimeMillis()-requestAt>30000)))requestLyrics(tr,key);
  if(!key.equals(anchorKey)||anchorWorld!=mc.world){shownLine="";previousLine="";shownLineIndex=-1;captureAnchor(false);anchorKey=key;anchorWorld=mc.world;}else if(lyricAnchor.is("Перед игроком"))captureAnchor(false);
  double position=tr.position+(tr.playing?Math.min(2,Math.max(0,(System.currentTimeMillis()-tr.sampled)/1000.0)):0);
  String line="";int lineIndex=-1;double lyricPosition=Math.max(0,position+syncAdjust.d());
  List<Line> lyricLines=lines;
  if(lyrics.on()&&key.equals(lyricsKey)&&!lyricLines.isEmpty()){
   for(int i=0;i<lyricLines.size();i++)if(!lyricLines.get(i).text.isBlank()){line=lyricLines.get(i).text;lineIndex=i;break;}
   for(int i=0;i<lyricLines.size();i++){Line l=lyricLines.get(i);if(l.at>lyricPosition)break;if(!l.text.isBlank()){line=l.text;lineIndex=i;}}
  }
  if(lineIndex>=0&&!chunkMode.is("Строка")){
   double start=lyricLines.get(lineIndex).at,end=lineIndex+1<lyricLines.size()?lyricLines.get(lineIndex+1).at:tr.duration;
   line=LyricChunks.select(line,chunkMode.is("1 слово")?1:2,start,end,lyricPosition);
  }
  if(!line.equals(shownLine)||lineIndex!=shownLineIndex){
   previousX=textX();previousY=textY();previousZ=textZ();previousLine=shownLine;
   if(!line.isBlank()&&lyricAnchor.is("Каждая строка"))captureAnchor(true);
   shownLine=line;shownLineIndex=lineIndex;changedAt=System.currentTimeMillis()-(previousLine.isBlank()?(long)(lyricTransition.d()*1000):0);
  }
 }
 private void captureAnchor(boolean scattered){var player=MinecraftClient.getInstance().player;if(player==null)return;var pos=player.getEyePos();var dir=player.getRotationVec(1);ax=pos.x;ay=pos.y;az=pos.z;dx=dir.x;dy=dir.y;dz=dir.z;var random=java.util.concurrent.ThreadLocalRandom.current();scatterSide=scattered?(random.nextDouble()*2-1)*lyricSpread.d():0;scatterY=scattered?(random.nextDouble()*2-1)*lyricSpreadY.d():0;}
 @Override protected void draw(){var mc=MinecraftClient.getInstance();boolean editing=mc.currentScreen instanceof dev.montana.gui.ClickGui gui&&gui.hudEditor();Track tr=track;w=210;h=70;
  if(!editing&&DynamicIsland.I!=null&&DynamicIsland.I.showingMusic())return;
  if(tr==null){shownLine="";previousLine="";anchorKey="";HudStyle.panel(0,0,w,h,10);Font.SEMIBOLD.drawMid("Media Player",13,20,14,0xffeef3fb);Font.MEDIUM.drawMid(mediaError.isBlank()?"Нет активной медиасессии":mediaError,13,40,11,0xff9aa6b8);return;}
  double position=tr.position+(tr.playing?Math.min(2,Math.max(0,(System.currentTimeMillis()-tr.sampled)/1000.0)):0);
  HudStyle.panel(0,0,w,h,10);R2D.rect(9,9,38,38,7,0x56232c39);for(int i=0;i<4;i++){float level=tr.playing?(float)(.28+.72*(.5+.5*Math.sin(Montana.time()*3.2+i*1.7))):.25f;float height=4+15*level;R2D.rect(17+i*6,28-height/2,3,height,1.5f,0xffe3e6e9);}Font.SEMIBOLD.drawMid(Font.SEMIBOLD.trim(tr.title,12,144),56,18,12,0xffeef3fb);Font.MEDIUM.drawMid(Font.MEDIUM.trim(tr.artist,10.5f,144),56,34,10.5f,0xff9aa6b8);String key=tr.title+"\n"+tr.artist;String status=System.currentTimeMillis()-seekStatusAt<3500?seekStatus:!lyrics.on()?"":requestFailed?"Ошибка поиска":!key.equals(lyricsKey)?"Поиск...":lines.isEmpty()?(plainOnly?"Без тайминга":"Нет синхр. текста"):"";
  R2D.rect(56,48,142,3,1.5f,0x44ffffff);if(tr.duration>0)R2D.rect(56,48,(float)(142*Math.max(0,Math.min(1,position/tr.duration))),3,1.5f,Colors.accent());
  Font.MEDIUM.drawMid(formatTime(position)+" / "+(tr.duration>0?formatTime(tr.duration):"--:--"),56,61,8,0xffbac5d4);if(!status.isEmpty())Font.MEDIUM.drawMidRight(Font.MEDIUM.trim(status,8,80),198,61,8,0xff9aa6b8);

 }
 private static String formatTime(double seconds){long t=(long)Math.max(0,seconds);return String.format(Locale.ROOT,"%d:%02d",t/60,t%60);}
 /** The chat exposes the mouse cursor; never intercept clicks in other screens or gameplay. */
 public boolean seekClick(int button,int action){
  var mc=MinecraftClient.getInstance();Track tr=track;if(DynamicIsland.I!=null&&DynamicIsland.I.showingMusic())return false;if(!(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)||button!=0||action!=1||tr==null||tr.duration<=0||scale<=0)return false;
  float mx=(float)(mc.mouse.getX()*mc.getWindow().getFramebufferWidth()/mc.getWindow().getWidth()/R2D.unit()), my=(float)(mc.mouse.getY()*mc.getWindow().getFramebufferHeight()/mc.getWindow().getHeight()/R2D.unit());float x=(mx-fx*R2D.width())/scale,y=(my-fy*R2D.height())/scale;
  if(x<56||x>198||y<43||y>55)return false;Process p=process;if(p==null||!p.isAlive()){seekStatus="Нет связи с Windows";seekStatusAt=System.currentTimeMillis();return true;}
  JsonObject cmd=new JsonObject();cmd.addProperty("title",tr.title);cmd.addProperty("artist",tr.artist);cmd.addProperty("seconds",tr.duration*Math.max(0,Math.min(1,(x-56)/142.0)));String message=cmd.toString();Path dir=commandDir;
  seekStatus="Перемотка...";seekStatusAt=System.currentTimeMillis();Thread sender=new Thread(()->{try{if(dir==null)throw new IOException("No media control directory");Path part=Files.createTempFile(dir,"command-",".tmp");try{Files.writeString(part,message,StandardCharsets.UTF_8);Files.move(part,dir.resolve("seek.json"),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(part);}}catch(IOException e){seekStatus="Не удалось перемотать";seekStatusAt=System.currentTimeMillis();}},"Montana-media-seek");sender.setDaemon(true);sender.start();return true;
 }
 private boolean worldVisible() { var mc=MinecraftClient.getInstance(); return world.on() && track!=null && mc.player!=null && !anchorKey.isEmpty() && !(mc.currentScreen instanceof dev.montana.gui.ClickGui gui && gui.hudEditor()); }
 private double textX(){return ax+dx*lyricDistance.d()+(Math.hypot(dx,dz)<.001?1:dz/Math.hypot(dx,dz))*(lyricOffset.d()+scatterSide);}
 private double textY(){return ay+dy*lyricDistance.d()+lyricHeight.d()+scatterY;}
 private double textZ(){return az+dz*lyricDistance.d()-(Math.hypot(dx,dz)<.001?0:dx/Math.hypot(dx,dz))*(lyricOffset.d()+scatterSide);}
 private float progress(){return Anim.easeOutCubic((System.currentTimeMillis()-changedAt)/(lyricTransition.f()*1000));}
 private float sizeWorld(){return lyricSize.f()/30f*.35f;}
 private int estimatedWordIndex(){
  Track tr=track;List<Line> ls=lines;int i=shownLineIndex;
  if(!chunkMode.is("Строка")||!wordHighlight.on()||tr==null||i<0||i>=ls.size()||!ls.get(i).text.equals(shownLine)||!lyricsKey.equals(tr.title+"\n"+tr.artist))return -1;
  double start=ls.get(i).at,end=i+1<ls.size()?ls.get(i+1).at:tr.duration;
  if(end<=start||end-start>25)return -1;
  double position=tr.position+(tr.playing?Math.min(2,Math.max(0,(System.currentTimeMillis()-tr.sampled)/1000.0)):0)+syncAdjust.d();
  return KaraokeTiming.estimate(shownLine,start,end,position);
 }

 private List<String> wrap(String line,float size){
  List<String> rows=new ArrayList<>();String current="";
  for(String word:line.split("\\s+")){String next=current.isEmpty()?word:current+" "+word;if(Font.BOLD.width(next,size)>size*13&&!current.isEmpty()){rows.add(current);current=word;}else current=next;}
  if(!current.isEmpty())rows.add(current);if(rows.size()>3){rows=new ArrayList<>(rows.subList(0,3));rows.set(2,Font.BOLD.trim(rows.get(2),size,size*13));}return rows;
 }
 /** Background and particles are submitted to the depth-aware world batch. */
 @Override public void onRender3D(float td){
  if(!worldVisible())return;
  if(lyricAnchor.is("Перед игроком")){var player=MinecraftClient.getInstance().player;var p=player.getLerpedPos(td);var dir=player.getRotationVec(td);ax=p.x;ay=p.y+(player.getEyeY()-player.getY());az=p.z;dx=dir.x;dy=dir.y;dz=dir.z;}
  if(shownLine.isBlank())return;
  double x=textX(),y=textY(),z=textZ();float size=sizeWorld(),a=lyricOpacity.f()*progress();List<String> rows=wrap(shownLine,size);
  float width=0;for(String row:rows)width=Math.max(width,Font.BOLD.width(row,size));
  int oldBlend=W3D.blend;W3D.blend=W3D.ALPHA;
  try {
   if(lyricPanel.on()){
    double hw=width/2+size*.45, hh=rows.size()*size*(mixedWords.on()?(0.72+wordHeightVariation.f()):.65)+size*.22;
    // Keep the panel behind glyphs independent of the camera's quaternion convention.
    double vx=x-W3D.cx,vy=y-W3D.cy,vz=z-W3D.cz,vl=Math.sqrt(vx*vx+vy*vy+vz*vz);
    if(vl>1e-6){vx*=.03/vl;vy*=.03/vl;vz*=.03/vl;}else{vx=vy=vz=0;}
    double bx=x+vx,by=y+vy,bz=z+vz;
    int bg=Colors.withAlphaF(0x101114,.64f*a);
    W3D.quad(bx-W3D.rx*hw-W3D.ux*hh,by-W3D.ry*hw-W3D.uy*hh,bz-W3D.rz*hw-W3D.uz*hh,
     bx+W3D.rx*hw-W3D.ux*hh,by+W3D.ry*hw-W3D.uy*hh,bz+W3D.rz*hw-W3D.uz*hh,
     bx+W3D.rx*hw+W3D.ux*hh,by+W3D.ry*hw+W3D.uy*hh,bz+W3D.rz*hw+W3D.uz*hh,
     bx-W3D.rx*hw+W3D.ux*hh,by-W3D.ry*hw+W3D.uy*hh,bz-W3D.rz*hw+W3D.uz*hh,bg,bg,bg,bg);
   }
   if(lyricEffect.is("Частицы")||lyricEffect.is("Свечение + частицы")){
    W3D.blend=W3D.ADD;double time=Montana.time()*lyricSpeed.d();
    for(int i=0;i<12;i++){double phase=time*.65+i*2.399, fx=(Math.sin(phase*.75+i)*.55)*Math.max(width,size),fy=Math.sin(phase*1.3)*size*(rows.size()*.7+1);
     double px=x+W3D.rx*fx+W3D.ux*fy,py=y+W3D.ry*fx+W3D.uy*fy,pz=z+W3D.rz*fx+W3D.uz*fy;
     W3D.sprite(px,py,pz,size*.08f,Colors.mulAlpha(lyricColor.get(i/12f),a*.65f));}
   }
  }finally{W3D.blend=oldBlend;}
 }
 /** Called after world batches so background cannot paint over text. */
 public void renderWorldText(float td){
  if(!worldVisible())return;float p=progress();
  drawWorldLyric(previousLine,1-p,p,false,previousX,previousY,previousZ);drawWorldLyric(shownLine,p,1-p,true,textX(),textY(),textZ());
 }
 private void drawWorldLyric(String line,float alpha,float motion,boolean entering,double x,double y,double z){
  if(line.isBlank()||alpha<.01f)return;String style=entering?lyricEnter.get():lyricExit.get();float shift=0,side=0,scale=1;
  switch(style){case "Плавный подъём" -> shift=(entering?1:-1)*motion*.12f;case "Слева" -> side=-motion*.4f;case "Справа" -> side=motion*.4f;case "Масштаб" -> scale=1-motion*.35f;case "Упругость" -> scale=1-motion*.35f+(float)Math.sin((1-motion)*Math.PI*2)*motion*.13f;}
  if(entering&&lyricIdle.is("Парение"))shift+=(float)Math.sin(Montana.time()*lyricSpeed.f()*1.5f)*.035f;
  if(entering&&lyricIdle.is("Пульсация"))scale*=1+.035f*(float)Math.sin(Montana.time()*lyricSpeed.f()*2);
  x+=W3D.rx*side;y+=W3D.ry*side;z+=W3D.rz*side;
  int reveal=switch(style){case "Краска"->1;case "Чернила"->2;case "Слева направо"->3;case "Сверху вниз"->4;case "По буквам"->5;case "Растворение"->6;case "Из центра"->7;case "Волна краски"->8;case "Пятна краски"->9;case "Световой мазок"->10;default->0;};
  float size=sizeWorld()*scale;List<String> rows=wrap(line,size);float a=(reveal==0?alpha:1)*lyricOpacity.f();
  int c1=Colors.mulAlpha(lyricColor.get(0),a),c2=lyricGradient.on()?Colors.mulAlpha(lyricColor2.get(.5f),a):c1;
  float glow=(lyricEffect.is("Свечение")||lyricEffect.is("Свечение + частицы"))?lyricGlow.f():lyricEffect.is("Пульсация")?lyricGlow.f()*(.45f+.55f*(float)(.5+.5*Math.sin(Montana.time()*lyricSpeed.d()*3))):0, wave=lyricEffect.is("Волна")?size*.12f:style.equals("Волна букв")?size*.18f*motion:0,phase=Montana.time()*lyricSpeed.f()*3;
  int target=entering?estimatedWordIndex():-1, wordOffset=0;float t=Montana.time()*lyricSpeed.f();
  float wet=0f;
  if(mixedWords.on()) {drawMixedWords(rows,size,x,y,z,shift,c1,c2,glow,wave,phase,t,wet,reveal,alpha,target);return;}
  for(int i=0;i<rows.size();i++){float dy=((rows.size()-1)/2f-i)*size*1.18f+shift;String row=rows.get(i);
   Matcher words=WORD_PATTERN.matcher(row);float start=0,end=0;int count=0;
   while(words.find()){if(wordOffset+count==target){start=(Font.BOLD.width(row.substring(0,words.start()),size)-Font.BOLD.width(row,size)/2f)/size;end=(Font.BOLD.width(row.substring(0,words.end()),size)-Font.BOLD.width(row,size)/2f)/size;}count++;}wordOffset+=count;
   double rx=x+W3D.ux*dy,ry=y+W3D.uy*dy,rz=z+W3D.uz*dy;
   Font.BOLD.drawWorld(row,rx,ry,rz,size,c1,c2,glow,wave,phase,false,lyricShader.index(),t,lyricShaderStrength.f(),wet,reveal,alpha,start,end,end>start?wordBrightness.f():0,1f,0xffffffff);}


 }
 private void drawMixedWords(List<String> rows,float size,double x,double y,double z,float shift,int c1,int c2,float glow,float wave,float phase,float t,float wet,int reveal,float alpha,int highlighted){
  int total=0;for(String row:rows){Matcher m=WORD_PATTERN.matcher(row);while(m.find())total++;}int offset=0;
  for(int r=0;r<rows.size();r++){
   List<String> words=new ArrayList<>();Matcher matcher=WORD_PATTERN.matcher(rows.get(r));while(matcher.find())words.add(matcher.group());if(words.isEmpty())continue;
   float[] sizes=new float[words.size()], widths=new float[words.size()];float rowWidth=0,gap=size*.19f;
   for(int i=0;i<words.size();i++){int n=offset+i;float pattern=(float)Math.sin((n+1)*2.399+words.get(i).hashCode()*.0001);sizes[i]=size*(1+wordSizeVariation.f()*pattern);if(wordMotion.is("Пульсация"))sizes[i]*=1+wordMotionStrength.f()*.35f*(float)Math.sin(t*1.8+indexPhase(n));widths[i]=Font.BOLD.width(words.get(i),sizes[i]);rowWidth+=widths[i];if(i>0)rowWidth+=gap;}
   float fit=Math.min(1f,size*13/Math.max(.001f,rowWidth));float cursor=-rowWidth*fit*.5f;
   for(int i=0;i<words.size();i++){
    int index=offset+i;float ws=sizes[i]*fit,ww=widths[i]*fit;float side=cursor+ww*.5f;cursor+=ww+gap*fit;
    float vert=((rows.size()-1)/2f-r)*size*(1.4f+wordHeightVariation.f()*2)+shift+(float)Math.sin(index*2.1+1)*size*wordHeightVariation.f();
    if(wordMotion.is("Парение"))vert+=size*wordMotionStrength.f()*(float)Math.sin(t*1.3+indexPhase(index));else if(wordMotion.is("Волна"))vert+=size*wordMotionStrength.f()*(float)Math.sin(t*2.2-index*.8);
    double px=x+W3D.rx*side+W3D.ux*vert,py=y+W3D.ry*side+W3D.uy*vert,pz=z+W3D.rz*side+W3D.uz*vert;
    float delay=wordStagger.f(),local=Math.max(0,Math.min(1,alpha*(1+delay)-(total<=1?0:(float)index/(total-1)*delay)));
    int left=c1,right=c2;if(mixedWordColors.on()){float mix=(index%3)*.5f;int tint=Colors.lerp(lyricColor.get(0),lyricColor2.get(.5f),mix);left=right=Colors.mulAlpha(tint,lyricOpacity.f()*(reveal==0?alpha:1));}
    if(reveal==0&&alpha>.001f){float f=Math.min(1,local/alpha);left=Colors.mulAlpha(left,f);right=Colors.mulAlpha(right,f);}
    float half=ww/(2*Math.max(ws,.001f));Font.BOLD.drawWorld(words.get(i),px,py,pz,ws,left,right,glow,wave,phase+i*.45f,false,lyricShader.index(),t,lyricShaderStrength.f(),wet,reveal,local,-half,half,index==highlighted?wordBrightness.f():0,1f,0xffffffff);
   }offset+=words.size();
  }
 }

 private static float indexPhase(int index){return index*1.77f;}

}
