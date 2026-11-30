package dev.montana.modules;

import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Colors;
import dev.montana.fx.Puddles;
import dev.montana.render.W3D;
import dev.montana.util.Compat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.BackgroundRenderer;
import java.util.concurrent.ThreadLocalRandom;

/** Клиентский дождь: падение и отдельные живущие в мире следы на открытой поверхности. */
public final class RealisticRain extends Module {
 public static RealisticRain I;
 private final Puddles surfaces=new Puddles();
 private final BoolSetting hideSquareSplash=bool("Скрыть квадратные брызги Minecraft",true);
 private final BoolSetting replace=bool("Экспериментальные капли вместо дождя",true),water=bool("Круги только на воде",false),ground=bool("Капли на земле",true),glow=bool("Блики на воде",true);
 private final ColorSetting rainColor=color("Цвет дождя",ColorSetting.Mode.CUSTOM,0xffb9cfe0),waterColor=color("Цвет бликов",ColorSetting.Mode.CUSTOM,0xff8fb8e8);
 private final NumberSetting density=num("Интенсивность",10,240,10,100),radius=num("Радиус",6,24,1,16),opacity=num("Яркость дождя",.05,1,.05,.45),rippleSize=num("Размер кругов",.15,1.5,.05,.65),rippleLife=num("Время кругов",.3,2,.1,1),glowStrength=num("Яркость бликов",0,1,.05,.45);
 private final NumberSetting length=num("Длина капель",.2,1.5,.05,.65),thickness=num("Толщина капель",.005,.04,.005,.015),wind=num("Наклон дождя",-.8,.8,.05,.12);
 private final BoolSetting puddles=bool("Лужи на земле",true), splashes=bool("Брызги при падении",true),mood=bool("Атмосфера дождя",true);
 private final ColorSetting puddleColor=color("Цвет луж",ColorSetting.Mode.CUSTOM,0xff9b75c9);
 private final NumberSetting puddleSize=num("Размер луж",.5,4,.1,2),puddleAmount=num("Количество луж",0,100,5,55),puddleOpacity=num("Яркость луж",.05,.95,.05,.65);
 private final ModeSetting puddleStyle=mode("Стиль луж","Отражения (SSR)","Отражения (SSR)","Простые");
 private final ModeSetting puddleWeather=mode("Лужи появляются","Во время дождя","Во время дождя","Всегда");
 private final NumberSetting reflection=num("Сила отражений",0,2,.1,1.2), puddleRipples=num("Рябь луж",0,2,.1,.75), ringLight=num("Яркость колец",0,2,.1,.55), puddleRadius=num("Радиус луж",6,24,1,16);
 private final BoolSetting puddleQuality=bool("Качество отражений",true),wetFloor=bool("Мокрый пол",false),waterReflections=bool("Мягкие отражения в воде",true);
 private final NumberSetting wetFloorStrength=num("Сила мокрого пола",0,1,.05,.9), puddleRingSize=num("Размер колец луж",.5,3,.1,1.6);
 private static final int MAX_DROPS=300, MAX_RIPPLES=180, MAX_PUDDLES=24;
 private static final class Puddle {
  double x,y,z,r; float age,life,phase; final HashSet<Long> cells=new HashSet<>();final List<List<double[]>> polygons=new ArrayList<>();
  boolean contains(double px,double pz){double dx=px-x,dz=pz-z,angle=Math.atan2(dz,dx),edge=r*(.88+.08*Math.sin(3*angle+phase*6.28)+.04*Math.cos(5*angle+phase*4));return dx*dx+dz*dz<edge*edge&&cells.contains(cell((int)Math.floor(px),(int)Math.floor(pz)));}
 }
 private static long cell(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 private final ArrayList<Puddle> pools=new ArrayList<>();
 private final ArrayList<Drop> drops=new ArrayList<>();private final ArrayList<Ripple> ripples=new ArrayList<>();
 private ClientWorld world;private double accumulator;private boolean hideVanillaCached;
 private static final class Drop {double x,y,z,surface,velocity;boolean water;}
 private static final class Ripple {double x,y,z;boolean water;float age,life,scale,phase;int baseX,baseZ,waterMask;}
 public RealisticRain(){super("Realistic Rain & Ripples","Мокрые поверхности, вода с мягкими отражениями и рябью",Category.VISUALS,"cloud-rain");I=this;waterColor.visibleIf(()->water.on()||puddles.on()||waterReflections.on());rippleSize.visibleIf(water::on);glowStrength.visibleIf(glow::on);puddleColor.visibleIf(()->puddles.on()||wetFloor.on());wetFloorStrength.visibleIf(wetFloor::on);puddleRingSize.visibleIf(puddles::on);puddleSize.visibleIf(puddles::on);}
 public void releaseSurfaces(){surfaces.close();}
 public void onEnable(){clear();}public void onDisable(){clear();}
 private void clear(){surfaces.clear();drops.clear();ripples.clear();pools.clear();world=null;accumulator=0;hideVanillaCached=false;}
 /** Не подавляем чужой шейдерпак и осадки в снежных биомах. */
 public boolean hideVanilla(){return isEnabled()&&hideVanillaCached;}
 public boolean hideSquareSplashes(){return isEnabled()&&hideSquareSplash.on();}
 private boolean computeHideVanilla(){var mc=MinecraftClient.getInstance();if(!isEnabled()||!replace.on()||Compat.shaderPackActive()||mc.world==null||mc.player==null||mc.world.getRegistryKey()!=World.OVERWORLD||mc.world.getRainGradient(1)<.05)return false;BlockPos p=mc.player.getBlockPos();return mc.world.getBiome(p).value().getPrecipitation(p,mc.world.getSeaLevel())==Biome.Precipitation.RAIN;}
 public void onTick(){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){clear();return;}if(world!=mc.world){clear();world=mc.world;}if(mc.isPaused())return;hideVanillaCached=computeHideVanilla();
  if(!WetFloor.active()&&(puddles.on()||wetFloor.on()||waterReflections.on()))surfaces.tick(world,(int)puddleRadius.d(),puddleWeather.is("Всегда"),waterReflections.on());
  var player=mc.player;var r=ThreadLocalRandom.current();
  for(int i=drops.size()-1;i>=0;i--){Drop d=drops.get(i);d.y-=d.velocity*.05;if(d.y<=d.surface){if((d.water&&water.on())||(!d.water&&(ground.on()||puddles.on()))){Ripple q=new Ripple();q.x=d.x;q.y=d.surface+.015;q.z=d.z;q.water=d.water;q.life=rippleLife.f()*(.75f+r.nextFloat()*.5f);q.scale=.7f+r.nextFloat()*.6f;q.phase=r.nextFloat();if(q.water)cacheWater(q);if(ripples.size()<MAX_RIPPLES)ripples.add(q);
   // Ground puddles are rendered as a continuous surface, not polygon fragments.
   }drops.remove(i);}else if(Math.abs(d.x-player.getX())>radius.d()*1.5||Math.abs(d.z-player.getZ())>radius.d()*1.5)drops.remove(i);}
  for(int i=ripples.size()-1;i>=0;i--){Ripple q=ripples.get(i);q.age+=.05f;if(q.age>=q.life||Math.abs(q.x-player.getX())>radius.d()*1.5||Math.abs(q.z-player.getZ())>radius.d()*1.5)ripples.remove(i);}
  pools.removeIf(q->{q.age+=.05f;return q.age>=q.life || Math.abs(q.x-player.getX())>radius.d()*1.5 || Math.abs(q.z-player.getZ())>radius.d()*1.5;});
  if(dev.montana.fx.VisualWeather.snow()>.001f||world.getRegistryKey()!=World.OVERWORLD||world.getRainGradient(1)<.05f){accumulator=0;return;}
  accumulator=Math.min(16,accumulator+density.d()*Optimization.fxScale()*world.getRainGradient(1)/20.0);
  while(accumulator>=1&&drops.size()<MAX_DROPS){accumulator--;double a=r.nextDouble()*Math.PI*2,dist=Math.sqrt(r.nextDouble())*radius.d();double x=player.getX()+Math.cos(a)*dist,z=player.getZ()+Math.sin(a)*dist;int bx=(int)Math.floor(x),bz=(int)Math.floor(z);if(!world.isChunkLoaded(bx>>4,bz>>4))continue;int top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,bx,bz);BlockPos pos=new BlockPos(bx,top-1,bz);if(Math.abs(top-player.getY())>8||!world.hasRain(pos.up()))continue;var fluid=world.getFluidState(pos);boolean wet=fluid.isIn(FluidTags.WATER);double surface;if(wet)surface=pos.getY()+fluid.getHeight(world,pos);else {var shape=world.getBlockState(pos).getCollisionShape(world,pos);if(shape.isEmpty())continue;surface=pos.getY()+shape.getMax(Direction.Axis.Y);}Drop d=new Drop();d.x=x;d.z=z;d.surface=surface;d.y=surface+3+r.nextDouble()*6;d.velocity=13+r.nextDouble()*7;d.water=wet;drops.add(d);}
 }
 /** Clips the irregular wet surface to exposed, level block tops once at spawn. */
 private void spawnPuddle(Drop d,ThreadLocalRandom random){
  Puddle p=new Puddle();p.x=d.x;p.z=d.z;p.y=d.surface+.016;p.r=.65+random.nextDouble()*.65;p.life=22+random.nextFloat()*18;p.phase=random.nextFloat();
  for(Puddle other:pools)if(Math.hypot(other.x-p.x,other.z-p.z)<Math.min(other.r,p.r)*1.15)return;
  int bx=(int)Math.floor(p.x),bz=(int)Math.floor(p.z);List<double[]> outline=new ArrayList<>();
  for(int i=0;i<32;i++){double a=2*Math.PI*i/32,rad=p.r*(.88+.08*Math.sin(3*a+p.phase*6.28)+.04*Math.cos(5*a+p.phase*4));outline.add(new double[]{p.x+Math.cos(a)*rad,p.z+Math.sin(a)*rad});}
  for(int x=bx-2;x<=bx+2;x++)for(int z=bz-2;z<=bz+2;z++){
   List<double[]> poly=outline;poly=clip(poly,0,x,true);poly=clip(poly,0,x+1,false);poly=clip(poly,1,z,true);poly=clip(poly,1,z+1,false);if(poly.size()<3)continue;
   if(!world.isChunkLoaded(x>>4,z>>4))continue;int top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);BlockPos pos=new BlockPos(x,top-1,z);if(!world.hasRain(pos.up())||!world.getFluidState(pos).isEmpty())continue;
   var shape=world.getBlockState(pos).getCollisionShape(world,pos);if(shape.isEmpty()||Math.abs(pos.getY()+shape.getMax(Direction.Axis.Y)-d.surface)>.04)continue;
   var bounds=shape.getBoundingBox();if(bounds.minX>.02||bounds.maxX<.98||bounds.minZ>.02||bounds.maxZ<.98)continue;
   p.cells.add(cell(x,z));p.polygons.add(poly);
  }
  if(!p.polygons.isEmpty())pools.add(p);
 }
 private static List<double[]> clip(List<double[]> src,int axis,double edge,boolean greater){
  List<double[]> out=new ArrayList<>();if(src.isEmpty())return out;double[] a=src.get(src.size()-1);boolean ain=greater?a[axis]>=edge:a[axis]<=edge;
  for(double[] b:src){boolean bin=greater?b[axis]>=edge:b[axis]<=edge;if(ain!=bin){double t=(edge-a[axis])/(b[axis]-a[axis]);out.add(new double[]{a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t});}if(bin)out.add(b);a=b;ain=bin;}return out;
 }
 public Fog rainFog(Fog original,Camera camera,BackgroundRenderer.FogType type){
  var mc=MinecraftClient.getInstance();if(!isEnabled()||!mood.on()||Compat.shaderPackActive()||mc.world==null||mc.world.getRegistryKey()!=World.OVERWORLD||mc.world.getRainGradient(1)<.05f||camera.getSubmersionType()!=CameraSubmersionType.NONE||type!=BackgroundRenderer.FogType.FOG_TERRAIN||original.end()<12)return original;
  float rain=Math.max(0,Math.min(1,mc.world.getRainGradient(1)));
  // Preserve vanilla's local fog colour and gently pull it toward the actual sky.
  // A hard fixed blue tint and a fixed 64-block cutoff made the old fog look muddy.
  int sky=mc.world.getSkyColor(camera.getPos(),1f);
  float sr=((sky>>16)&255)/255f,sg=((sky>>8)&255)/255f,sb=(sky&255)/255f;
  float tint=.16f*rain;
  float end=Math.max(original.start()+8f,original.end()*(1f-.20f*rain));
  float start=Math.min(original.start(),end*.62f);
  return new Fog(start,end,original.shape(),
      original.red()*(1-tint)+(sr*.82f+.18f)*tint,
      original.green()*(1-tint)+(sg*.84f+.19f)*tint,
      original.blue()*(1-tint)+(sb*.88f+.20f)*tint,original.alpha());
 }
 private void renderPool(Puddle p){
  float fade=Math.min(1,p.age*.6f)*Math.min(1,(p.life-p.age)*.3f),opacity=puddleOpacity.f()*fade;int tint=puddleColor.get(p.phase);
  int base=Colors.mulAlpha(Colors.lerp(0xff101320,tint,.22f),opacity);int inner=Colors.mulAlpha(Colors.lerp(0xff171827,tint,.38f),opacity);
  for(List<double[]> poly:p.polygons){double[] a=poly.get(0);for(int i=1;i+1<poly.size();i++){double[] b=poly.get(i),c=poly.get(i+1);W3D.tri(a[0],p.y,a[1],b[0],p.y,b[1],c[0],p.y,c[1],base,inner,base);}}
  // Soft expanding ripples are clipped to the wet surface, never to dry ground.
  double phase=(p.age*.48+p.phase)%1;double radius=.12+phase*p.r*.7;float ripple=(float)Math.sin(Math.PI*phase)*fade;
  for(int k=0;k<3;k++){double r=radius-k*.075;if(r<.04)continue;int col=Colors.mulAlpha(tint,opacity*ripple*(.60f-k*.15f));double width=.022+k*.006;int seg=32;
   for(int i=0;i<seg;i++){double a=2*Math.PI*i/seg,b=2*Math.PI*(i+1)/seg;double x1=p.x+Math.cos(a)*r,z1=p.z+Math.sin(a)*r,x2=p.x+Math.cos(b)*r,z2=p.z+Math.sin(b)*r;
    if(!p.contains(x1,z1)||!p.contains(x2,z2))continue;double innerR=Math.max(0,r-width);double ix1=p.x+Math.cos(a)*innerR,iz1=p.z+Math.sin(a)*innerR,ix2=p.x+Math.cos(b)*innerR,iz2=p.z+Math.sin(b)*innerR;
    if(!p.contains(ix1,iz1)||!p.contains(ix2,iz2))continue;W3D.quad(x1,p.y+.003,z1,x2,p.y+.003,z2,ix2,p.y+.003,iz2,ix1,p.y+.003,iz1,col,col,Colors.mulAlpha(col,.2f),Colors.mulAlpha(col,.2f));
   }
  }
 }
 private void cacheWater(Ripple q){q.baseX=(int)Math.floor(q.x);q.baseZ=(int)Math.floor(q.z);int by=(int)Math.floor(q.y-.06);for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){BlockPos p=new BlockPos(q.baseX+dx,by,q.baseZ+dz);if(!world.isChunkLoaded(p))continue;var f=world.getFluidState(p);if(f.isIn(FluidTags.WATER)&&Math.abs(p.getY()+f.getHeight(world,p)-(q.y-.015))<.12)q.waterMask|=1<<((dx+2)*5+dz+2);}}
 private boolean waterAt(Ripple q,double x,double z){int dx=(int)Math.floor(x)-q.baseX,dz=(int)Math.floor(z)-q.baseZ;return dx>=-2&&dx<=2&&dz>=-2&&dz<=2&&(q.waterMask&(1<<((dx+2)*5+dz+2)))!=0;}
 public void onRender3D(float td){if(world==null)return;float partial=Math.max(0,Math.min(1,td));int rain=rainColor.get();for(Drop d:drops){if(!hideVanillaCached)break; double y=Math.max(d.surface,d.y+d.velocity*.05*(1-partial));float near=(float)Math.min(1,Math.max(0,(y-d.surface)/.8));int c=Colors.mulAlpha(rain,opacity.f()*near);double tx=-wind.d()*length.d(),tz=-wind.d()*length.d()*.3,L=length.d();float vis=opacity.f()*near;W3D.line(d.x,y,d.z,d.x+tx,y+L,d.z+tz,thickness.f()*.55f,Colors.mulAlpha(c,.55f),Colors.mulAlpha(c,0f));W3D.line(d.x,y,d.z,d.x+tx*.22,y+L*.22,d.z+tz*.22,thickness.f()*.85f,Colors.mulAlpha(0xfff2f8ff,vis*.85f),Colors.mulAlpha(0xfff2f8ff,vis*.15f));}
  if(!WetFloor.active()&&(puddles.on()||wetFloor.on()||waterReflections.on()))surfaces.render(puddles.on()?puddleAmount.f()/100f:0,puddleOpacity.f(),reflection.f(),puddles.on()?puddleRipples.f():0,ringLight.f(),(int)puddleRadius.d(),puddleQuality.on()&&!Optimization.lowQuality(),puddleColor.get(),wetFloor.on()?wetFloorStrength.f():0,puddleRingSize.f(),puddleSize.f(),puddleStyle.is("Отражения (SSR)"));
  // Broad irregular wet patches with subdued animated highlights.
  for(Puddle q:pools)renderPool(q);
  for(Ripple q:ripples){float t=Math.max(0,Math.min(1,(q.age+partial*.05f)/q.life));float fade=(float)(Math.sin(Math.PI*t)*Math.pow(1-t,.45));if(q.water){double rad=(.03+t*rippleSize.d())*q.scale;int col=Colors.mulAlpha(waterColor.get(q.phase),fade*(.20f+glowStrength.f()*.5f));for(int ring=0;ring<(Optimization.lowQuality()?1:3);ring++){double rr=rad-ring*.085;if(rr<.03)continue;int c=Colors.mulAlpha(col,1f-ring*.22f);int segs=Optimization.lowQuality()?16:24;for(int i=0;i<segs;i++){double a=(i+.5)*Math.PI*2/segs;if(waterAt(q,q.x+Math.cos(a)*rr,q.z+Math.sin(a)*rr))W3D.ringH(q.x,q.y,q.z,rr,.012f,segs,0,c,c,(double)i/segs,(double)(i+1)/segs);}}if(glow.on())W3D.disc(q.x,q.y+.002,q.z,Math.min(.20,rad*.35),Colors.mulAlpha(col,.3f*glowStrength.f()));}else{int c=Colors.mulAlpha(rain,fade*opacity.f()*.55f);
   if(ground.on()&&splashes.on()&&t<.6f){float st=t/.6f,fadeDrop=(1-st)*opacity.f();for(int i=0;i<5;i++){double a=q.phase*6.283+i*1.2566,rr=.02+st*.11,yy=q.y+Math.sin(st*Math.PI)*.09;double px=q.x+Math.cos(a)*rr,pz=q.z+Math.sin(a)*rr,vx=Math.cos(a)*.022,vz=Math.sin(a)*.022,vy=Math.cos(st*Math.PI)*.03;W3D.line(px-vx,yy-vy,pz-vz,px,yy,pz,.0055f,Colors.mulAlpha(0xfff4f9ff,0f),Colors.mulAlpha(0xfff4f9ff,fadeDrop*.75f));}W3D.ringH(q.x,q.y+.004,q.z,.03+st*.15,.006f,Optimization.lowQuality()?12:20,0,Colors.mulAlpha(0xffeaf4ff,fadeDrop*.32f));}
   }}
 }
}
