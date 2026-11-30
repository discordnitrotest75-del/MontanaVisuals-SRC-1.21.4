package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.AtmosphereMath;
import dev.montana.render.Colors;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
/** Bounded world-space blizzard; pooled flakes, cached roofs, one depth-tested atlas batch. */
public final class Snowfall extends Module {
 public static Snowfall I;
 private final ModeSetting style=mode("Вид снежинок","Мягкие хлопья","Мягкие хлопья","Кристаллы","Новогодний","Метель");
 private final BoolSetting snowOnly=bool("Только снежные биомы",false);
 private final ColorSetting flakeColor=color("Цвет снежинок",ColorSetting.Mode.CUSTOM,0xffeef7ff);
 private final NumberSetting density=num("Плотность",8,240,4,160),radius=num("Радиус снегопада",8,40,1,24),fallSpeed=num("Скорость падения",.3,2.5,.1,1.4),flakeSize=num("Размер хлопьев",.02,.14,.005,.035),wind=num("Ветер",-1,1,.05,.65);
 private final NumberSetting heading=num("Направление ветра",-180,180,5,-35),gusts=num("Порывы ветра",0,1,.05,.8),blurFar=num("Размытие вдали",0,1,.05,.55);
 private final BoolSetting glowFlakes=bool("Свечение снежинок",false);
 {group("Снег на земле");}
 private final BoolSetting groundSnow=bool("Снег на всём мире",true),snowyGrass=bool("Заснеженные бока травы",true),buryPlants=bool("Засыпать траву и папоротник",true),winterTint=bool("Зимние оттенки листвы",false),snowSteps=bool("Хруст снега под ногами",true);
 private final NumberSetting snowDepth=num("Толщина снега",1,3,1,1);
 private final BoolSetting accumulate=bool("Плавное появление снега",true);
 private final NumberSetting accumulationTime=num("Время появления (сек)",10,300,5,60);
 

 private static final int MAX=1536;
 private static final Identifier ATLAS=Identifier.of("montana","textures/misc/snowflakes.png");
 private final Flake[] flakes=new Flake[MAX],free=new Flake[MAX];private int count,freeCount,ticks,roofQueries;
 private final long[] keys=new long[2048];private final int[] heights=new int[2048],stamp=new int[2048];
 private ClientWorld world;private double vx,vz;
 private static final class Flake{double x,y,z,px,py,pz,roof;int gx,gz;float age,size,phase,fall,spin;}
 public static void fadeTick(){if(I!=null&&!I.isEnabled()&&I.world!=null){if(dev.montana.fx.VisualWeather.snow()>.001f)I.onTick();else I.clear();}}
 public static void fadeRender(float td){if(I!=null&&!I.isEnabled()&&I.world!=null)I.onRender3D(td);}
 public Snowfall(){super("Snowfall","Снегопад и обычные снежные слои во всех загруженных чанках (локально)",Category.VISUALS,"cloud-snow");I=this;settings.remove(snowyGrass);settings.remove(buryPlants);settings.remove(winterTint);Arrays.fill(keys,Long.MIN_VALUE);for(var s:java.util.List.of(snowyGrass,buryPlants,winterTint,snowSteps,snowDepth,accumulate,accumulationTime))s.visibleIf(groundSnow::on);button("Пресет: метель",this::reference);}
 public void reference(){style.set("Метель");groundSnow.set(true);snowOnly.set(false);heading.set(-35.0);flakeColor.set(0xffeef7ff);density.set(180.0);radius.set(24.0);fallSpeed.set(1.8);flakeSize.set(.035);wind.set(.75);gusts.set(.8);glowFlakes.set(false);setEnabled(true);}
 public static boolean snowSteps(){return I!=null&&I.snowSteps.on();}
 public static float storm(){return I!=null&&I.isEnabled()&&I.style.is("Метель")?Math.abs(I.wind.f()):0;}
 @Override public void onEnable(){clear();}
 @Override public void onDisable(){dev.montana.fx.SnowSurface.stop();}
 private void remove(int i){Flake f=flakes[i];flakes[i]=flakes[--count];flakes[count]=null;if(freeCount<MAX)free[freeCount++]=f;}
 private void clear(){dev.montana.fx.SnowCover.clear();while(count>0)remove(count-1);world=null;ticks=0;Arrays.fill(keys,Long.MIN_VALUE);Arrays.fill(stamp,0);}
 private double roof(int x,int z){
  int slot=AtmosphereMath.columnSlot(x,z);long key=((long)x<<32)^(z&0xffffffffL);
  if(keys[slot]==key&&ticks-stamp[slot]<20)return heights[slot];
  if(roofQueries>=128||!world.isChunkLoaded(x>>4,z>>4))return Double.NaN;
  roofQueries++;int y=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);keys[slot]=key;heights[slot]=y;stamp[slot]=ticks;return y;
 }
 @Override public void onTick(){
  var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null||mc.world.getRegistryKey()!=World.OVERWORLD){if(world!=null)clear();dev.montana.fx.SnowSurface.stop();dev.montana.fx.WinterWorld.disable();return;}
  if(world!=mc.world){clear();world=mc.world;}
  if(mc.isPaused())return;
  dev.montana.fx.SnowSurface.configure(isEnabled()&&groundSnow.on(),snowDepth.i(),accumulate.on(),accumulationTime.d());
  ticks++;roofQueries=0;boolean storm=style.is("Метель");double R=radius.d(),px=mc.player.getX(),py=mc.player.getY(),pz=mc.player.getZ();
  double angle=Math.toRadians(heading.d()),speed=wind.d()*(storm?6:2)*AtmosphereMath.gust(ticks*.05,gusts.f());vx=Math.cos(angle)*speed;vz=Math.sin(angle)*speed;
  for(int i=count-1;i>=0;i--){Flake f=flakes[i];f.px=f.x;f.py=f.y;f.pz=f.z;f.age+=.05f;
   f.x+=(vx+Math.sin(f.age*1.1+f.phase)*.28)*.05;f.z+=(vz+Math.cos(f.age*.8+f.phase)*.20)*.05;f.y-=f.fall*.05;
   double dx=f.x-px,dz=f.z-pz;if(dx*dx+dz*dz>(R+4)*(R+4)||f.y<py-10||f.y>py+30){remove(i);continue;}
   int bx=(int)Math.floor(f.x),bz=(int)Math.floor(f.z);
   if(bx!=f.gx||bz!=f.gz||(ticks+i)%20==0){double ground=roof(bx,bz);if(Double.isFinite(ground)){f.roof=ground;f.gx=bx;f.gz=bz;}else f.roof=Double.NaN;}
   if(f.y<=f.roof+.02){remove(i);}
  }
  boolean here=!snowOnly.on()||world.getBiome(mc.player.getBlockPos()).value().getPrecipitation(mc.player.getBlockPos(),world.getSeaLevel())==Biome.Precipitation.SNOW;
  int target=(int)((here?AtmosphereMath.target(density.d(),R,Optimization.fxScale(),storm):0)*dev.montana.fx.VisualWeather.snow());
  while(count>target)remove(count-1);
  int attempts=Math.min(128,(target-count)*2);
  var random=ThreadLocalRandom.current();for(int i=0;i<attempts&&count<target;i++)spawn(random,px,py,pz,R);
 }
 private void spawn(ThreadLocalRandom r,double px,double py,double pz,double R){
  double a=r.nextDouble()*Math.PI*2,d=Math.sqrt(r.nextDouble())*R,x=px+Math.cos(a)*d,z=pz+Math.sin(a)*d;
  int bx=(int)Math.floor(x),bz=(int)Math.floor(z);double roof=roof(bx,bz);if(!Double.isFinite(roof))return;
  double top=py+18,bottom=Math.max(roof+.05,py-6);if(bottom>=top)return;
  Flake f=freeCount>0?free[--freeCount]:new Flake();free[freeCount]=null;
  f.x=f.px=x;f.z=f.pz=z;f.y=f.py=bottom+r.nextDouble()*(top-bottom);f.gx=bx;f.gz=bz;f.roof=roof;f.age=0;f.phase=r.nextFloat()*6.2831853f;
  f.size=flakeSize.f()*(.55f+r.nextFloat()*.9f);f.fall=fallSpeed.f()*(.8f+r.nextFloat()*.7f);f.spin=(r.nextFloat()-.5f)*1.2f;flakes[count++]=f;
 }
 @Override public void onRender3D(float td){
  if(world==null)return;
  if(count==0)return;float partial=AtmosphereMath.clamp(td,0,1);double R=radius.d(),r2=R*R;
  boolean storm=style.is("Метель"),simple=storm||style.is("Мягкие хлопья")||Optimization.lowQuality();float blur=blurFar.f();
  var mc=MinecraftClient.getInstance();double focal=mc.getWindow().getFramebufferHeight()/(2*Math.tan(Math.toRadians(mc.options.getFov().getValue())*.5));
  int old=W3D.blend;W3D.blend=W3D.ALPHA;
  try{for(int i=0;i<count;i++){Flake f=flakes[i];if(!Double.isFinite(f.roof))continue;double x=f.px+(f.x-f.px)*partial,y=f.py+(f.y-f.py)*partial,z=f.pz+(f.z-f.pz)*partial;
   double dx=x-W3D.cx,dy=y-W3D.cy,dz=z-W3D.cz,hs=dx*dx+dz*dz;if(hs>r2||dx*W3D.fx+dy*W3D.fy+dz*W3D.fz<-.3)continue;
   double d=Math.sqrt(hs+dy*dy);float alpha=(1-AtmosphereMath.smooth((float)(r2*.42),(float)r2,(float)hs))*AtmosphereMath.smooth(.2f,.9f,(float)d)*Math.min(1,f.age*3);
   if(alpha<.02f)continue;float far=AtmosphereMath.smooth(5,(float)(R*.8),(float)d)*blur,near=(1-AtmosphereMath.smooth(.6f,2.8f,(float)d))*blur;
   float size=f.size*(1+far*.6f+near*1.3f),squash=1;double rot=f.phase+f.age*f.spin;int v=Math.floorMod((int)(f.phase*7919),8);float u0,u1,v0,v1;
   if(simple||d>9||far>.35){u0=64.5f/512;u1=127.5f/512;v0=384.5f/512;v1=447.5f/512;}
   else {double pixels=size*2*focal/Math.max(.2,d);int cell=pixels>64?128:pixels>32?64:32;int row=cell==128?(v/4)*128:cell==64?256:320;int col=cell==128?v%4:v;u0=(col*cell+.5f)/512;u1=(col*cell+cell-.5f)/512;v0=(row+.5f)/512;v1=(row+cell-.5f)/512;squash=.6f+.4f*Math.abs((float)Math.cos(f.age*f.spin+f.phase));}
   if(storm){double sx=vx*W3D.rx-f.fall*W3D.ry+vz*W3D.rz,sy=vx*W3D.ux-f.fall*W3D.uy+vz*W3D.uz;rot=Math.atan2(-sx,sy);squash=1.1f+Math.min(1.8f,(float)Math.hypot(sx,sy)*.22f);}
   int color=flakeColor.get(f.phase/6.2831853f);if(style.is("Новогодний")&&i%9==0)color=Colors.lerp(color,0xffffe0b6,.28f);
   if(glowFlakes.on()&&!Optimization.lowQuality()&&d<12)W3D.texSprite(ATLAS,x,y,z,size*1.7f,0,1,.5f/512,384.5f/512,63.5f/512,447.5f/512,Colors.mulAlpha(color,alpha*.09f));
   W3D.texSprite(ATLAS,x,y,z,size,rot,squash,u0,v0,u1,v1,Colors.mulAlpha(color,alpha*(.88f-far*.32f)));
  }}finally{W3D.blend=old;}
 }
}
