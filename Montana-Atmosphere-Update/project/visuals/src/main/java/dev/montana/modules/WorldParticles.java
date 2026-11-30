package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Colors;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.registry.tag.FluidTags;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;

/** Частицы живут в координатах мира, а не привязаны к камере или игроку. */
public final class WorldParticles extends Module {
 private final ModeSetting style=mode("Стиль","Звёзды","Круги","Звёзды","Кометы","Светлячки","Снег");
 private final ColorSetting color=color("Цвет");
 private final NumberSetting rate=num("Частиц в секунду",1,100,1,18),radius=num("Радиус появления",3,24,1,10),size=num("Размер частицы",.03,.6,.01,.14),speed=num("Скорость",.1,3,.1,.6),life=num("Время жизни",.5,10,.5,4),gravity=num("Гравитация",-1,1,.05,0),alpha=num("Прозрачность",.1,1,.05,.8);
 public final NumberSetting gravityX=num("Гравитация X",-1,1,.05,0),gravityZ=num("Гравитация Z",-1,1,.05,0);
 public NumberSetting gravityY(){return gravity;}
 private final BoolSetting reflections=bool("Блики на мокрой поверхности",true), repel=bool("Отталкивать кликом",true);
 private final NumberSetting repelStrength=num("Сила отталкивания",.5,6,.25,2.5);
 private final NumberSetting reflectionStrength=num("Сила бликов",0,1,.05,.45);
 private static final int MAX=500; private int ticks;
 private final ArrayList<Particle> particles=new ArrayList<>();
 private ClientWorld world; private double accumulator;
 private static final class Particle {double x,y,z,px,py,pz,vx,vy,vz,ix,iy,iz;float age,lifetime,size,hue;String style;double floorY=Double.NaN;int floorX,floorZ;}
 public WorldParticles(){super("World Particles","Самостоятельные частицы в координатах мира",Category.VISUALS,"sparkles");reflectionStrength.visibleIf(reflections::on);repelStrength.visibleIf(repel::on);button("Настроить направление гравитации",()->MinecraftClient.getInstance().setScreen(new dev.montana.gui.GravityScreen(MinecraftClient.getInstance().currentScreen,this)));}
 public void onEnable(){particles.clear();world=null;accumulator=0;}
 public void onDisable(){particles.clear();world=null;}
 public void onTick(){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){particles.clear();world=null;return;}if(world!=mc.world){particles.clear();world=mc.world;accumulator=0;}
  double px=mc.player.getX(),py=mc.player.getY(),pz=mc.player.getZ(),maxDist=radius.d()*2.5;
  particles.removeIf(p->p.age>=p.lifetime || Math.abs(p.x-px)>maxDist || Math.abs(p.z-pz)>maxDist || Math.abs(p.y-py)>maxDist);
  ticks++;
  boolean rain=reflections.on() && world.getRainGradient(1)>.05f;
  for(Particle p:particles){p.px=p.x;p.py=p.y;p.pz=p.z;p.x+=(p.vx+p.ix)/20;p.y+=(p.vy+p.iy)/20;p.z+=(p.vz+p.iz)/20;p.ix*=.88;p.iy*=.88;p.iz*=.88;p.vx+=gravityX.d()/20;p.vy-=gravity.d()/20;p.vz+=gravityZ.d()/20;p.age+=.05f;
   if(rain && (ticks+(int)(p.hue*31))%5==0) sampleFloor(p);
   else if(!rain)p.floorY=Double.NaN;
  }
  if(mc.isPaused())return;
  accumulator=Math.min(accumulator+rate.d()*Optimization.fxScale()/20,MAX);var r=ThreadLocalRandom.current();while(accumulator>=1&&particles.size()<MAX){accumulator--;Particle p=new Particle();double rad=radius.d(),angle=r.nextDouble()*Math.PI*2,dist=Math.sqrt(r.nextDouble())*rad;p.x=px+Math.cos(angle)*dist;p.z=pz+Math.sin(angle)*dist;p.y=py-.5+r.nextDouble()*Math.min(8,rad);p.px=p.x;p.py=p.y;p.pz=p.z;p.style=style.get();float s=speed.f();p.vx=(r.nextDouble()-.5)*s;p.vy=(r.nextDouble()-.5)*s*.4;p.vz=(r.nextDouble()-.5)*s;p.lifetime=life.f()*(.8f+r.nextFloat()*.4f);p.size=size.f()*(.7f+r.nextFloat()*.6f);p.hue=r.nextFloat();if(p.style.equals("Кометы")){p.vx*=2;p.vy=-s*(1+r.nextDouble());p.vz*=2;}if(p.style.equals("Снег")){p.y=py+5+r.nextDouble()*3;p.py=p.y;p.vy=-s*.6;p.vx*=.3;p.vz*=.3;}particles.add(p);}
 }
 @Override public boolean onMouse(int button,int action){
  var mc=MinecraftClient.getInstance();if(!repel.on()||button!=0||action!=1||mc.player==null||mc.world==null||mc.currentScreen!=null)return false;
  var origin=mc.player.getEyePos();var ray=mc.player.getRotationVec(1);double limit=16;
  if(mc.crosshairTarget!=null&&mc.crosshairTarget.getType()!=net.minecraft.util.hit.HitResult.Type.MISS)limit=Math.min(limit,origin.distanceTo(mc.crosshairTarget.getPos()));
  Particle nearest=null;double best=limit;
  for(Particle p:particles){double x=p.x-origin.x,y=p.y-origin.y,z=p.z-origin.z;double along=x*ray.x+y*ray.y+z*ray.z;if(along<=0||along>=best)continue;double r=Math.max(.2,p.size*1.5);double off=Math.max(0,x*x+y*y+z*z-along*along);if(off<=r*r){nearest=p;best=along;}}
  if(nearest!=null){double x=nearest.x-origin.x-ray.x*best,y=nearest.y-origin.y-ray.y*best,z=nearest.z-origin.z-ray.z*best;double n=Math.sqrt(x*x+y*y+z*z);double strength=repelStrength.d();nearest.ix+=ray.x*strength+(n>.001?x/n*strength*.5:0);nearest.iy+=ray.y*strength+(n>.001?y/n*strength*.5:0);nearest.iz+=ray.z*strength+(n>.001?z/n*strength*.5:0);}
  return false;
 }
 private void sampleFloor(Particle p){
  p.floorY=Double.NaN;int x=(int)Math.floor(p.x),z=(int)Math.floor(p.z);if(!world.isChunkLoaded(x>>4,z>>4))return;
  int top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);BlockPos pos=new BlockPos(x,top-1,z);
  if(!world.hasRain(pos.up()))return;
  var fluid=world.getFluidState(pos);double y;
  if(fluid.isIn(FluidTags.WATER))y=pos.getY()+fluid.getHeight(world,pos);
  else {var shape=world.getBlockState(pos).getCollisionShape(world,pos);if(shape.isEmpty())return;y=pos.getY()+shape.getMax(Direction.Axis.Y);}
  if(p.y-y<0||p.y-y>5)return;p.floorX=x;p.floorZ=z;p.floorY=y+.018;
 }
 public void onRender3D(float td){for(Particle p:particles){float t=Math.min(1,Math.max(0,(p.age+td/20)/p.lifetime));float fade=Math.min(1,t*5)*Math.min(1,(1-t)*3);int c=Colors.mulAlpha(color.get(p.hue),fade*alpha.f());double x=p.px+(p.x-p.px)*td,y=p.py+(p.y-p.py)*td,z=p.pz+(p.z-p.pz)*td;if(p.style.equals("Звёзды")||(p.style.equals("Звёзды + сферы")&&p.hue<.45f)){W3D.star5(x,y,z,p.size*1.8f,(float)(p.age*.35+p.hue*6.28),c);W3D.sprite(x,y,z,p.size*.9f,Colors.mulAlpha(c,.35f));}else if(p.style.equals("Светлячки")){float fl=(float)(.55+.45*Math.sin(p.age*5+p.hue*40));W3D.sprite(x,y,z,p.size*1.6f,Colors.mulAlpha(c,.35f*fl));W3D.sprite(x,y,z,p.size*.6f,Colors.mulAlpha(Colors.lerp(c,0xffffffff,.5f),fl));}else if(p.style.equals("Кометы")){W3D.sprite(x,y,z,p.size,c);W3D.line(x,y,z,x-p.vx*.25,y-p.vy*.25,z-p.vz*.25,p.size*.45f,c,Colors.withAlpha(c,0));}else{W3D.sprite(x,y,z,p.size*1.5f,Colors.mulAlpha(c,.4f));W3D.sprite(x,y,z,p.size*.75f,c);}
   // Approximate colored light on an exposed wet surface; not a scene reflection.
   if(reflections.on()&&!Double.isNaN(p.floorY)&&Math.floor(x)==p.floorX&&Math.floor(z)==p.floorZ){
    float edge=(float)Math.min(Math.min(x-p.floorX,p.floorX+1-x),Math.min(z-p.floorZ,p.floorZ+1-z));
    float spread=Math.min(Math.max(0,edge*.95f),p.size*2.3f);
    if(spread>.015f){float heightFade=(float)Math.max(0,1-(y-p.floorY)/5);int reflected=Colors.mulAlpha(c,reflectionStrength.f()*heightFade*.7f);W3D.spritePlane(x,p.floorY,z,spread,reflected,1,0,0,0,0,1);}
   }
  }}
}
