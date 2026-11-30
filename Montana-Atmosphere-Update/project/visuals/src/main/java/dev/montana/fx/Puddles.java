package dev.montana.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.render.Shaders;
import dev.montana.render.W3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.registry.tag.FluidTags;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import java.util.ArrayList;
import java.util.HashMap;

/** A depth-tested wet surface, using a snapshot of the world for screen-space reflections. */
public final class Puddles {
 private static final class Tile {
  int x,z,light; double y; final float u,v;final int rgb;
  float wet=1f,a00=1f,a10=1f,a11=1f,a01=1f;
  Tile(int x,int z,double y,int light){this.x=x;this.z=z;this.y=y;this.light=light;u=WetSurfaceMath.coordinate(x);v=WetSurfaceMath.coordinate(z);int c=Math.round((.14f+.86f*light/15f)*255);rgb=(c<<16)|(c<<8)|c;}
 }
 private final ArrayList<Tile> tiles=new ArrayList<>();
 private final ArrayList<Tile> waterTiles=new ArrayList<>();
 private SimpleFramebuffer copy;
 private ClientWorld cachedWorld;
 private int lastX=Integer.MIN_VALUE,lastZ,lastRadius,refresh;
 private float wetness;private int reflectionBudget;
 public void rayBudget(int rays){reflectionBudget=Math.max(6,Math.min(36,rays));}
 public Puddles() {}
 private static final Tile NONE=new Tile(0,0,0,0);
 private static long cell(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 /** Rain blows a little way under roofs: covered floor next to wet ground fades smoothly from wet to dry, and every tile gets soft corner alphas (no hard cut at roof edges or at the radius). */
 private void smoothEdges(ClientWorld world){
  if(tiles.isEmpty())return;
  HashMap<Long,Tile> map=new HashMap<>(tiles.size()*2+16);
  for(Tile t:tiles)map.put(cell(t.x,t.z),t);
  HashMap<Long,Tile> covered=new HashMap<>();
  ArrayList<Tile> extra=new ArrayList<>();
  for(Tile t:tiles){
   int by=(int)Math.floor(t.y-.01);
   for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
    if(dx==0&&dz==0)continue;
    double dist=Math.sqrt(dx*dx+dz*dz);if(dist>2.3)continue;
    int nx=t.x+dx,nz=t.z+dz;long k=cell(nx,nz);
    if(map.containsKey(k))continue;
    float w=(float)Math.max(0,Math.min(1,1-(dist-.35)/2.2));
    Tile c=covered.get(k);
    if(c!=null){if(c!=NONE&&w>c.wet)c.wet=w;continue;}
    if(!world.isChunkLoaded(nx>>4,nz>>4)){covered.put(k,NONE);continue;}
    Tile f=floorNear(world,nx,nz,by,t.y);
    if(f==null){covered.put(k,NONE);continue;}
    f.wet=w;covered.put(k,f);extra.add(f);
   }
  }
  tiles.addAll(extra);
  for(Tile t:extra)map.put(cell(t.x,t.z),t);
  for(Tile t:tiles){t.a00=corner(map,t.x,t.z);t.a10=corner(map,t.x+1,t.z);t.a11=corner(map,t.x+1,t.z+1);t.a01=corner(map,t.x,t.z+1);}
 }
 private static float corner(HashMap<Long,Tile> map,int x,int z){
  float s=0;Tile t;
  if((t=map.get(cell(x-1,z-1)))!=null)s+=t.wet;
  if((t=map.get(cell(x,z-1)))!=null)s+=t.wet;
  if((t=map.get(cell(x-1,z)))!=null)s+=t.wet;
  if((t=map.get(cell(x,z)))!=null)s+=t.wet;
  return s*.25f;
 }
 private static Tile floorNear(ClientWorld world,int x,int z,int by,double refY){
  for(int k=0;k<3;k++){
   int y=by+(k==0?0:k==1?-1:1);
   BlockPos pos=new BlockPos(x,y,z),above=pos.up();
   if(world.isSkyVisible(above))return null;
   if(!world.getFluidState(pos).isEmpty()||!world.getFluidState(above).isEmpty())continue;
   var shape=world.getBlockState(pos).getCollisionShape(world,pos);if(shape.isEmpty())continue;
   var box=shape.getBoundingBox();if(box.minX>.001||box.minZ>.001||box.maxX<.999||box.maxZ<.999)continue;
   var up=world.getBlockState(above).getCollisionShape(world,above);
   if(!up.isEmpty()&&up.getMin(Direction.Axis.Y)<.05&&up.getMax(Direction.Axis.Y)>.5)continue;
   double sy=y+shape.getMax(Direction.Axis.Y)+.003;
   if(Math.abs(sy-refY)>1.05)continue;
   int light=Math.max(world.getLightLevel(LightType.BLOCK,above),world.getLightLevel(LightType.SKY,above)-world.getAmbientDarkness());
   return new Tile(x,z,sy,Math.max(0,Math.min(15,light)));
  }
  return null;
 }
 private static Tile localFloor(ClientWorld world,int x,int z,int py){
  // Search around feet, not the roof heightmap. Vertical search is strictly bounded.
  BlockPos.Mutable at=new BlockPos.Mutable(),above=new BlockPos.Mutable();
  for(int y=py+1;y>=Math.max(world.getBottomY(),py-5);y--){
   at.set(x,y,z);above.set(x,y+1,z);
   if(!world.getFluidState(at).isEmpty()||!world.getFluidState(above).isEmpty())continue;
   var shape=world.getBlockState(at).getCollisionShape(world,at);if(shape.isEmpty())continue;
   var bounds=shape.getBoundingBox();
   if(bounds.minX>.001||bounds.minZ>.001||bounds.maxX<.999||bounds.maxZ<.999)continue;
   var cover=world.getBlockState(above).getCollisionShape(world,above);
   if(!cover.isEmpty()&&cover.getMin(Direction.Axis.Y)<.05)continue;
   double surface=y+shape.getMax(Direction.Axis.Y)+.003;
   int light=Math.max(world.getLightLevel(LightType.BLOCK,above),world.getLightLevel(LightType.SKY,above)-world.getAmbientDarkness());
   return new Tile(x,z,surface,Math.max(0,Math.min(15,light)));
  }
  return null;
 }
 public void close(){clear();if(copy!=null){copy.delete();copy=null;}}
 public void clear(){tiles.clear();waterTiles.clear();cachedWorld=null;lastX=Integer.MIN_VALUE;refresh=0;wetness=0;}
 public void tick(ClientWorld world,int radius,boolean always,boolean waterReflections){tick(world,radius,always,waterReflections,false);}
 public void tick(ClientWorld world, int radius, boolean always, boolean waterReflections, boolean coveredAllowed) {
  radius=Math.max(4,Math.min(24,radius));
  var mc=MinecraftClient.getInstance(); if(world==null||mc.player==null){clear();return;}
  if(cachedWorld!=world){clear();cachedWorld=world;}
  float target=always?1f:world.getRainGradient(1f);
  if(always)wetness=1f; else wetness += (target-wetness)*(target>wetness?0.04f:0.002f);
  if(wetness<.002f&&!always&&!waterReflections)return;
  int px=mc.player.getBlockX(),pz=mc.player.getBlockZ();
  int interval=(px==lastX&&pz==lastZ&&radius==lastRadius)?20:5;
  if(++refresh<interval&&lastX!=Integer.MIN_VALUE)return;
  refresh=0;lastX=px;lastZ=pz;lastRadius=radius;tiles.clear();waterTiles.clear();
  int py=mc.player.getBlockY();
  for(int x=px-radius;x<=px+radius;x++)for(int z=pz-radius;z<=pz+radius;z++){
   if((x-px)*(x-px)+(z-pz)*(z-pz)>radius*radius||!world.isChunkLoaded(x>>4,z>>4))continue;
   int top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z);
   BlockPos pos=new BlockPos(x,top-1,z),above=pos.up();
   if(always&&coveredAllowed){
    Tile local=localFloor(world,x,z,py);
    if(local!=null){tiles.add(local);continue;}
   }
   if(Math.abs(top-py)>10||!world.getFluidState(pos).isEmpty())continue;
   if(!WetSurfaceMath.accepts(always,coveredAllowed,world.isSkyVisible(above),world.hasRain(above),world.getBiome(above).value().getPrecipitation(above,world.getSeaLevel())==Biome.Precipitation.RAIN))continue;
   var state=world.getBlockState(pos);var shape=state.getCollisionShape(world,pos);if(shape.isEmpty())continue;
   var box=shape.getBoundingBox();if(box.minX>.001||box.minZ>.001||box.maxX<.999||box.maxZ<.999)continue;
   double y=pos.getY()+shape.getMax(Direction.Axis.Y)+.003;
   int light=Math.max(world.getLightLevel(LightType.BLOCK,above),world.getLightLevel(LightType.SKY,above)-world.getAmbientDarkness());
   Tile t=new Tile(x,z,y,Math.max(0,Math.min(15,light)));tiles.add(t);
  }
  if(always&&coveredAllowed){for(Tile tile:tiles){tile.a00=tile.a10=tile.a11=tile.a01=1f;}}else smoothEdges(world);
  if(waterReflections){
   for(int x=px-radius;x<=px+radius;x++)for(int z=pz-radius;z<=pz+radius;z++){
    if((x-px)*(x-px)+(z-pz)*(z-pz)>radius*radius||!world.isChunkLoaded(x>>4,z>>4))continue;
    int top=world.getTopY(Heightmap.Type.MOTION_BLOCKING,x,z),floor=Math.max(world.getBottomY(),top-4);
    for(int y=top;y>=floor;y--){
     BlockPos pos=new BlockPos(x,y,z);var fluid=world.getFluidState(pos);
     if(!fluid.isIn(FluidTags.WATER))continue;
     BlockPos above=pos.up();
     if(!world.isSkyVisible(above))break;
     double surface=y+fluid.getHeight(world,pos)+.004;
     int light=Math.max(world.getLightLevel(LightType.BLOCK,above),world.getLightLevel(LightType.SKY,above)-world.getAmbientDarkness());
     waterTiles.add(new Tile(x,z,surface,Math.max(0,Math.min(15,light))));
     break;
    }
   }
  }
 }
 private void vertex(BufferBuilder b,float x,float y,float z,float u,float v,int rgb,float alpha){
  int a=Math.max(0,Math.min(255,Math.round(wetness*alpha*255)));b.vertex(x,y,z).texture(u,v).color((a<<24)|rgb);
 }
 private static void waterVertex(BufferBuilder b,float x,float y,float z,float u,float v,int rgb){
  b.vertex(x,y,z).texture(u,v).color(0xff000000|rgb);
 }
 public void render(float coverage,float opacity,float reflection,float ripple,float rings,int radius,boolean quality,int color,float wetFloorStrength,float rippleSize,float puddleSize,boolean allowSsr){
  boolean drawGround=!tiles.isEmpty()&&wetness>=.002f,drawWater=!waterTiles.isEmpty();
  if((!drawGround&&!drawWater)||Shaders.program(Shaders.PUDDLE)==null)return;
  var mc=MinecraftClient.getInstance();Framebuffer main=mc.getFramebuffer();int w=main.textureWidth,h=main.textureHeight;
  if(w<1||h<1)return;
  if(main.getDepthAttachment()<0)allowSsr=false;
  try {
   if(copy==null)copy=new SimpleFramebuffer(w,h,true);else if(copy.textureWidth!=w||copy.textureHeight!=h)copy.resize(w,h);
   GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,main.fbo);
   GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,copy.fbo);
   GlStateManager._glBlitFrameBuffer(0,0,w,h,0,0,w,h,GL11.GL_COLOR_BUFFER_BIT|(allowSsr?GL11.GL_DEPTH_BUFFER_BIT:0),GL11.GL_NEAREST);
   main.beginWrite(false);
   RenderSystem.setShaderTexture(0,copy.getColorAttachment());RenderSystem.setShaderTexture(1,copy.getDepthAttachment());
   RenderSystem.enableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableCull();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
   var shader=Shaders.use(Shaders.PUDDLE);Shaders.set(shader,"PuddleParams",W3D.time,coverage,opacity,ripple);
   Shaders.set(shader,"ReflectionSteps",reflectionBudget>0?reflectionBudget:(quality?36:18));
   Shaders.set(shader,"PuddleParams2",(float)radius,reflection,rings,allowSsr?(quality?1f:0f):-1f);Shaders.setColor(shader,"PuddleColor",color);Shaders.set(shader,"PuddleParams3",rippleSize,wetFloorStrength);Shaders.set(shader,"PuddleSize",puddleSize);
   int sky=mc.world.getSkyColor(mc.gameRenderer.getCamera().getPos(),1f);
   float daylight=Math.max(.12f,1f-mc.world.getAmbientDarkness()/12f);
   Shaders.set(shader,"SkyColor",((sky>>16)&255)/255f*daylight,((sky>>8)&255)/255f*daylight,(sky&255)/255f*daylight,wetFloorStrength);
   BufferBuilder b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
   if(drawGround)for(Tile t:tiles){float x=(float)(t.x-W3D.cx),y=(float)(t.y-W3D.cy),z=(float)(t.z-W3D.cz);float u=t.u,v=t.v;int rgb=t.rgb;
    // Every exposed block under rain receives one continuous wet film; only roofs and
    // non-precipitating biome surfaces stay dry. Puddle masks are layered on top in the shader.
    if(t.a00+t.a10+t.a11+t.a01<.02f)continue;vertex(b,x,y,z,u,v,rgb,t.a00);vertex(b,x,y,z+1,u,v+1,rgb,t.a01);vertex(b,x+1,y,z+1,u+1,v+1,rgb,t.a11);vertex(b,x+1,y,z,u+1,v,rgb,t.a10);
   }
   {var built=b.endNullable();if(built!=null)BufferRenderer.drawWithGlobalProgram(built);}
   if(drawWater){
    Shaders.set(shader,"PuddleParams",W3D.time,1f,Math.min(opacity,.72f),Math.min(ripple,.35f));
    Shaders.set(shader,"PuddleParams3",rippleSize,-1f);
    BufferBuilder wb=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
    for(Tile t:waterTiles){
     float x=(float)(t.x-W3D.cx),y=(float)(t.y-W3D.cy),z=(float)(t.z-W3D.cz),u=t.u,v=t.v;int rgb=t.rgb;
     waterVertex(wb,x,y,z,u,v,rgb);waterVertex(wb,x,y,z+1,u,v+1,rgb);
     waterVertex(wb,x+1,y,z+1,u+1,v+1,rgb);waterVertex(wb,x+1,y,z,u+1,v,rgb);
    }
    BufferRenderer.drawWithGlobalProgram(wb.end());
   }
  } finally {main.beginWrite(false);RenderSystem.setShaderTexture(0,0);RenderSystem.setShaderTexture(1,0);dev.montana.render.W3D.restoreState();}
 }
}
