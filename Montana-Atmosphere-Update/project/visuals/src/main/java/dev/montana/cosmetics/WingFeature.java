package dev.montana.cosmetics;

import dev.montana.core.ModuleManager;
import dev.montana.modules.Cosmetics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

/** Original pixel-model wings, attached to the vanilla body (including crouching). */
public final class WingFeature extends FeatureRenderer<PlayerEntityRenderState,PlayerEntityModel> {
 private final ModelPart left,right,detailLeft,detailRight;
 private static final Identifier NORTH=Identifier.of("montana","textures/cosmetics/wing_north.png");
 private static final Identifier SHADOW=Identifier.of("montana","textures/cosmetics/wing_shadow.png");
 public WingFeature(FeatureRendererContext<PlayerEntityRenderState,PlayerEntityModel> context){
  super(context);
  ModelData data=new ModelData();ModelPartData root=data.getRoot();
  for(int side : new int[]{-1,1}){
   ModelPartBuilder b=ModelPartBuilder.create();
   // Layered rectangular feathers in the same pixel scale as a player model.
   cube(b,side,1,1,3,6,4,1,0,0);cube(b,side,5,2,3,6,4,1,0,0);
   cube(b,side,2,5,3,3,6,1,0,12);cube(b,side,5,5,3,3,8,1,0,12);
   cube(b,side,8,5,3,3,7,1,0,12);cube(b,side,11,4,3,3,6,1,0,12);
   cube(b,side,1,1,2.5f,11,1,1,0,26);
   root.addChild(side==1?"left":"right",b,ModelTransform.pivot(0,0,0));
  }
  ModelPart model=TexturedModelData.of(data,64,64).createModel();left=model.getChild("left");right=model.getChild("right");
  ModelData extra=new ModelData();
  for(int side:new int[]{-1,1}){
   ModelPartBuilder b=ModelPartBuilder.create();cube(b,side,1,1,2.7f,10.5f,1.2f,1,0,26);
   for(int i=0;i<7;i++){float x=1.5f+i*1.75f,y=2+i*.38f,length=7.5f+(float)Math.sin(i/6f*Math.PI)*4;
    cube(b,side,x,y,3,1.9f,length,1,0,12);cube(b,side,x+.3f,y+length-.2f,3,.95f,1.9f,.8f,0,12);
   }extra.getRoot().addChild(side==1?"left":"right",b,ModelTransform.NONE);
  }
  ModelPart detail=TexturedModelData.of(extra,64,64).createModel();detailLeft=detail.getChild("left");detailRight=detail.getChild("right");
 }
 private static void cube(ModelPartBuilder b,int side,float x,float y,float z,float w,float h,float d,int u,int v){
  b.uv(u,v).cuboid(side==1?x:-x-w,y,z,w,h,d);
 }
 @Override public void render(MatrixStack m,VertexConsumerProvider vertices,int light,PlayerEntityRenderState state,float yaw,float pitch){
  var mc=MinecraftClient.getInstance();Cosmetics c=ModuleManager.get(Cosmetics.class);
  if(mc.player==null||state.id!=mc.player.getId()||state.invisible||state.spectator||c==null||!c.isEnabled()||!c.wings()||state.equippedChestStack.isOf(Items.ELYTRA))return;
  float motion=(float)Math.sin(state.age*.09f)*.09f+Math.min(.16f,Math.abs(state.limbAmplitudeMultiplier)*.12f);
  ModelPart l=c.detailedWings()?detailLeft:left,r=c.detailedWings()?detailRight:right;
  l.yaw=-.16f-motion;r.yaw=.16f+motion;l.roll=-.035f;r.roll=.035f;
  m.push();try{getContextModel().body.rotate(m);
  var vc=vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(c.shadowWings()?SHADOW:NORTH));
  l.render(m,vc,light,OverlayTexture.DEFAULT_UV);r.render(m,vc,light,OverlayTexture.DEFAULT_UV);}finally{m.pop();}
 }
}
