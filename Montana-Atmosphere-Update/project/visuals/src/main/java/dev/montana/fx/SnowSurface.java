package dev.montana.fx;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.render.W3D;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import java.util.*;
/** World-anchored vanilla-textured flat layers. No world writes, chunk invalidation or renderer reloads.
 * Heightmap sampling is bounded (1024 columns / 2 ms per tick), cached per loaded chunk, near first.
 * The same continuous global height drives rendering AND cosmetic particle support.
 */
public final class SnowSurface {
 private SnowSurface(){}
 private static final Identifier TEXTURE=Identifier.of("minecraft","textures/block/snow.png");
 private static final Map<Long,Tile> tiles=new HashMap<>();
 private static final ArrayList<Long> plan=new ArrayList<>();
 private static final BlockPos.Mutable POS=new BlockPos.Mutable();
 private static ClientWorld world;private static int cx=Integer.MIN_VALUE,cz,range,cursor,ticks,depth=1;
 private static float progress,previous;private static boolean requested,smooth=true;private static double seconds=60;
 private static final class Tile {final int x,z;final int[] y=new int[256],born=new int[256];final byte[] sky=new byte[256],block=new byte[256];int scan;Tile(int x,int z){this.x=x;this.z=z;Arrays.fill(y,Integer.MIN_VALUE);}}
 private static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 public static void configure(boolean on,int layers,boolean gradual,double duration){requested=on;depth=Math.max(1,Math.min(3,layers));smooth=gradual;seconds=duration;}
 public static void stop(){requested=false;}
 public static void clear(){tiles.clear();plan.clear();world=null;cx=Integer.MIN_VALUE;cursor=ticks=0;progress=previous=0;}
 public static boolean active(){return world!=null&&progress>0;}
 public static void tick(){
  var mc=MinecraftClient.getInstance();if(mc.world==null||mc.player==null||mc.world.getRegistryKey()!=net.minecraft.world.World.OVERWORLD){clear();return;}
  if(mc.isPaused())return;
  if(world!=mc.world){clear();world=mc.world;}
  previous=progress;progress=SnowTransition.step(progress,requested?1:0,.05,smooth?Math.max(10,seconds):0);ticks++;
  if(progress<=0&&!requested){tiles.clear();plan.clear();cx=Integer.MIN_VALUE;return;}
  int x=mc.player.getBlockX()>>4,z=mc.player.getBlockZ()>>4,r=Math.max(2,Math.min(32,mc.options.getViewDistance().getValue()));
  if(x!=cx||z!=cz||r!=range){cx=x;cz=z;range=r;plan.clear();cursor=0;
   for(int ring=0;ring<=r;ring++)for(int dz=-ring;dz<=ring;dz++)for(int dx=-ring;dx<=ring;dx++)if(Math.max(Math.abs(dx),Math.abs(dz))==ring)plan.add(key(x+dx,z+dz));
   tiles.entrySet().removeIf(e->Math.abs(e.getValue().x-cx)>range||Math.abs(e.getValue().z-cz)>range);
  }
  long until=System.nanoTime()+2_000_000L;int samples=0,visited=0;
  while(!plan.isEmpty()&&samples<1024&&visited<plan.size()&&System.nanoTime()<until){
   if(cursor>=plan.size())cursor=0;long k=plan.get(cursor);int tx=(int)(k>>32),tz=(int)k;
   if(!world.isChunkLoaded(tx,tz)){tiles.remove(k);cursor++;visited++;continue;}
   Tile tile=tiles.computeIfAbsent(k,q->new Tile(tx,tz));
   while(tile.scan<256&&samples<1024&&System.nanoTime()<until){sample(tile,tile.scan++);samples++;}
   if(tile.scan==256){tile.scan=0;cursor++;visited++;}else break;
  }
 }
 private static void sample(Tile t,int i){
  int x=t.x*16+(i&15),z=t.z*16+(i>>4),top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);
  int old=t.y[i],result=Integer.MIN_VALUE;
  if(top>world.getBottomY()){
   POS.set(x,top-1,z);var base=world.getBlockState(POS);
   boolean solid=(base.getBlock() instanceof LeavesBlock||base.isSideSolidFullSquare(world,POS,Direction.UP))&&!base.isOf(Blocks.ICE)&&!base.isOf(Blocks.PACKED_ICE)&&!base.isOf(Blocks.BLUE_ICE)&&!base.isOf(Blocks.BARRIER)&&base.getFluidState().isEmpty();
   POS.set(x,top,z);var above=world.getBlockState(POS);
   if(solid&&above.isAir()&&world.getLightLevel(LightType.SKY,POS)==15){result=top;t.sky[i]=(byte)world.getLightLevel(LightType.SKY,POS);t.block[i]=(byte)world.getLightLevel(LightType.BLOCK,POS);}
  }
  if(result!=old)t.born[i]=ticks;t.y[i]=result;
 }
 private static float local(Tile t,int i,float partial){return SnowTransition.smooth(Math.min(1,(ticks+partial-t.born[i])/12f));}
 /** Visible top at x/z, or NaN. Real snow uses the full visible layer, not its shorter collision box. */
 public static double top(ClientWorld w,double x,double z){
  if(w==null||!Double.isFinite(x)||!Double.isFinite(z))return Double.NaN;
  int bx=(int)Math.floor(x),bz=(int)Math.floor(z);if(!w.isChunkLoaded(bx>>4,bz>>4))return Double.NaN;
  int y=w.getTopY(Heightmap.Type.MOTION_BLOCKING,bx,bz);BlockPos p=new BlockPos(bx,y-1,bz);var base=w.getBlockState(p);var above=w.getBlockState(p.up());
  if(base.isOf(Blocks.SNOW))return p.getY()+base.get(SnowBlock.LAYERS)/8.0;
  if(above.isOf(Blocks.SNOW))return y+above.get(SnowBlock.LAYERS)/8.0;
  if(w!=world||progress<=0)return Double.NaN;Tile t=tiles.get(key(bx>>4,bz>>4));if(t==null)return Double.NaN;int i=(bx&15)|((bz&15)<<4);
  return t.y[i]==Integer.MIN_VALUE?Double.NaN:t.y[i]+depth/8.0*SnowTransition.smooth(progress)*local(t,i,0);
 }
 public static boolean onGround(net.minecraft.world.World w,BlockPos ground){if(w!=world)return false;double top=top(world,ground.getX()+.5,ground.getZ()+.5);return Double.isFinite(top)&&top>ground.getY()+1&&top<=ground.getY()+1.4;}
 public static void render(float partial){
  if(!active()||!W3D.active)return;partial=Math.max(0,Math.min(1,partial));float height=depth/8f*SnowTransition.smooth(previous+(progress-previous)*partial);if(height<=.0001)return;
  var mc=MinecraftClient.getInstance();if(mc.world!=world)return;
  int dark=world.getAmbientDarkness();float gamma=(float)(double)mc.options.getGamma().getValue();Fog fog=RenderSystem.getShaderFog();
  BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);int faces=0;
  outer:for(long k:plan){Tile tile=tiles.get(k);if(tile==null||!world.isChunkLoaded(tile.x,tile.z))continue;
   double tx=tile.x*16+8-W3D.cx,tz=tile.z*16+8-W3D.cz;if(tx*W3D.fx+tz*W3D.fz<-24)continue;
   for(int i=0;i<256;i++){
    if(tile.y[i]==Integer.MIN_VALUE)continue;int wx=tile.x*16+(i&15),wz=tile.z*16+(i>>4);double dx=wx+.5-W3D.cx,dz=wz+.5-W3D.cz,dy=tile.y[i]-W3D.cy,dist=Math.sqrt(dx*dx+dy*dy+dz*dz);
    if(dx*W3D.fx+dy*W3D.fy+dz*W3D.fz<-2)continue;
    if(fog!=null&&fog.alpha()>=.99&&dist>=fog.end())continue;
    float own=local(tile,i,partial),h=height*own;if(h<.0001)continue;
    float light=Math.max(.12f,Math.max(tile.block[i]/15f,(tile.sky[i]-dark)/15f));light=light/(4-3*light);light=light+(1-(float)Math.pow(1-light,4)-light)*Math.max(0,Math.min(1,gamma));
    int v=Math.min(255,(int)((.08f+.92f*light)*255));int c=0xff000000|(v<<16)|(v<<8)|v;
    float x=(float)(wx-W3D.cx),z=(float)(wz-W3D.cz),y=(float)(tile.y[i]-W3D.cy)+.001f,top=y+h;
    quad(b,x,top,z,x,top,z+1,x+1,top,z+1,x+1,top,z,c);faces++;
    // Flat, square vanilla-style rims. No rounded caps or per-player drift field.
    for(int side=0;side<4;side++){
     int nx=wx+(side==0?-1:side==1?1:0),nz=wz+(side==2?-1:side==3?1:0);Tile n=tiles.get(key(nx>>4,nz>>4));int ni=(nx&15)|((nz&15)<<4);
     if(n!=null&&n.y[ni]==tile.y[i]&&local(n,ni,partial)>=own-.001f)continue;
     int shade=(c&0xff000000)|((int)(v*.78f)*0x010101);
     if(side==0)quad(b,x,y,z,x,top,z,x,top,z+1,x,y,z+1,shade);
     else if(side==1)quad(b,x+1,y,z,x+1,y,z+1,x+1,top,z+1,x+1,top,z,shade);
     else if(side==2)quad(b,x,y,z,x+1,y,z,x+1,top,z,x,top,z,shade);
     else quad(b,x,y,z+1,x,top,z+1,x+1,top,z+1,x+1,y,z+1,shade);faces++;
    }
    if(faces>=65536)break outer;
   }
  }
  BuiltBuffer built=b.endNullable();if(built==null)return;
  RenderSystem.enableDepthTest();RenderSystem.depthMask(true);RenderSystem.disableCull();RenderSystem.disableBlend();
  try{RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);RenderSystem.setShaderTexture(0,TEXTURE);BufferRenderer.drawWithGlobalProgram(built);}
  finally{W3D.restoreState();}
 }
 private static void quad(BufferBuilder b,float x,float y,float z,float X,float Y,float Z,float a,float d,float c,float A,float D,float C,int color){
  b.vertex(x,y,z).texture(0,0).color(color);b.vertex(X,Y,Z).texture(0,1).color(color);b.vertex(a,d,c).texture(1,1).color(color);b.vertex(A,D,C).texture(1,0).color(color);
 }
}
