package dev.montana.cosmetics;
import dev.montana.core.ModuleManager;
import dev.montana.modules.Cosmetics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.feature.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Independent local slots, attached to the animated head and body of the player. */
public final class AccessoryFeature extends FeatureRenderer<PlayerEntityRenderState,PlayerEntityModel> {
 private final ModelPart coat,coatTrim,scarfTail;
 private final ModelPart cap,crown,wreath,hat,glasses,backpack,crystal,catEars,bunnyEars,miniPack,horns,beanie,goggles,techPack,santaHat,giftPack,reindeer,treePack,garland,reindeerNose,treeStar,scarf,headphones,wizard,creeperPack,creeperFace,beePack,beeStripes,beeWings;
 private final ModelPart snowCrown,elfHat,elfTrim,snowmanTop,snowmanTopFace,snowmanPack,snowmanFace,sleighPack,bellPack,bellClappers;
 private final ModelPart[] bulbs=new ModelPart[10];
 private static final Identifier WHITE=Identifier.of("montana","textures/misc/white.png");
 private static final int FULL_BRIGHT=0xF000F0;
 private static final int[] LIGHTS={0xffff4d5e,0xffffd166,0xff6fe3ff,0xff8dff8a,0xffff87c5};
 private static final Identifier CLOTH=Identifier.of("montana","textures/cosmetics/accessory_cloth.png"), GOLD=Identifier.of("montana","textures/cosmetics/accessory_gold.png"), LEAF=Identifier.of("montana","textures/cosmetics/accessory_leaf.png"), DARK=Identifier.of("montana","textures/cosmetics/accessory_dark.png"), PURPLE=Identifier.of("montana","textures/cosmetics/accessory_purple.png"), HOLIDAY=Identifier.of("montana","textures/cosmetics/accessory_holiday.png"), XMAS=Identifier.of("montana","textures/cosmetics/accessory_xmas.png");
 public AccessoryFeature(FeatureRendererContext<PlayerEntityRenderState,PlayerEntityModel> context){super(context);
  ModelData d=new ModelData();var root=d.getRoot();
  var b=ModelPartBuilder.create().uv(0,0).cuboid(-4.3f,-8.8f,-4.3f,8.6f,1.4f,8.6f).uv(0,20).cuboid(-4.2f,-8,-6.5f,8.4f,.4f,2.5f);root.addChild("cap",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.5f,-9.2f,-4.5f,9,1.4f,9);for(int i=0;i<4;i++){float x=-4+i*2.4f;b.uv(0,20).cuboid(x,-11,-4.5f,1,2,1);b.uv(0,20).cuboid(x,-11,3.5f,1,2,1);}root.addChild("crown",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.6f,-8.7f,-4.6f,9.2f,1.3f,1.2f).cuboid(-4.6f,-8.7f,3.4f,9.2f,1.3f,1.2f).cuboid(-4.6f,-8.7f,-3.4f,1.2f,1.3f,6.8f).cuboid(3.4f,-8.7f,-3.4f,1.2f,1.3f,6.8f);root.addChild("wreath",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-6,-8.5f,-6,12,.8f,12).uv(0,20).cuboid(-3.8f,-12,-3.8f,7.6f,3.5f,7.6f);root.addChild("hat",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.3f,-5.5f,-4.55f,3.7f,2.3f,.55f).cuboid(.6f,-5.5f,-4.55f,3.7f,2.3f,.55f).cuboid(-.6f,-4.7f,-4.6f,1.2f,.45f,.6f).cuboid(-4.6f,-5.2f,-4, .5f,.5f,4).cuboid(4.1f,-5.2f,-4,.5f,.5f,4);root.addChild("glasses",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4,2,2.4f,8,9,3).uv(0,24).cuboid(-3.2f,5,5.3f,6.4f,4,1).cuboid(-3.5f,2,1.9f,1,8,.7f).cuboid(2.5f,2,1.9f,1,8,.7f);root.addChild("backpack",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-3.5f,2.5f,2.5f,7,8,3).uv(0,24).cuboid(-1.5f,4,5,3,4,2);root.addChild("crystal",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.1f,-11.4f,-2.7f,2.8f,3.2f,1.8f).cuboid(1.3f,-11.4f,-2.7f,2.8f,3.2f,1.8f).uv(0,20).cuboid(-3.5f,-10.8f,-2.9f,1.6f,2,0.5f).cuboid(1.9f,-10.8f,-2.9f,1.6f,2,0.5f);root.addChild("catEars",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-3.7f,-14,-1.8f,2.2f,6,1.4f).cuboid(1.5f,-14,-1.8f,2.2f,6,1.4f).uv(0,20).cuboid(-3.3f,-13.2f,-2,1.4f,4.2f,.35f).cuboid(1.9f,-13.2f,-2,1.4f,4.2f,.35f);root.addChild("bunnyEars",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-3,3.5f,2.4f,6,6.5f,2.5f).uv(0,24).cuboid(-2.5f,6,4.8f,5,2.6f,.7f).cuboid(-3,2.8f,2.2f,6,1.4f,2.8f);root.addChild("miniPack",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.3f,-9,-4.3f,8.6f,1.2f,8.6f).uv(0,20).cuboid(-3.8f,-11.2f,-3.8f,7.6f,2.4f,7.6f).cuboid(-1,-12,-1,2,1,2);root.addChild("beanie",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4,-10,-1.4f,1.6f,2.2f,1.6f).cuboid(2.4f,-10,-1.4f,1.6f,2.2f,1.6f).uv(0,20).cuboid(-4.6f,-11.5f,-1.3f,1.4f,1.8f,1.4f).cuboid(3.2f,-11.5f,-1.3f,1.4f,1.8f,1.4f);root.addChild("horns",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4.5f,-5.8f,-4.7f,4,3,1).cuboid(.5f,-5.8f,-4.7f,4,3,1).cuboid(-.5f,-4.8f,-4.7f,1,.7f,1).uv(0,20).cuboid(-4.6f,-5,-3.8f,.6f,.8f,7.6f).cuboid(4,-5,-3.8f,.6f,.8f,7.6f);root.addChild("goggles",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-3.5f,2.5f,2.5f,7,8,3.5f).uv(0,24).cuboid(-2.8f,3.2f,5.8f,5.6f,6.4f,.6f).cuboid(-1,4,6.35f,2,4,.35f).cuboid(-4,3,3,.6f,6,2).cuboid(3.4f,3,3,.6f,6,2);root.addChild("techPack",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,0).cuboid(-4,-9,-4,8,1.2f,8).cuboid(-3.4f,-11,-3.4f,6.8f,2.1f,6.8f).cuboid(-2.5f,-12.8f,-2.2f,5,1.9f,5).cuboid(-1.7f,-14.3f,-.9f,3.4f,1.6f,3.4f).cuboid(-1,-15.4f,.6f,2,1.2f,2.4f).uv(0,12).cuboid(-4.5f,-9.3f,-4.5f,9,1.5f,9).cuboid(-.9f,-16.2f,2.2f,1.8f,1.8f,1.8f);root.addChild("santaHat",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(0,40).cuboid(-3.5f,2.5f,2.3f,7,7,4).uv(0,0).cuboid(-.8f,2.3f,2.1f,1.6f,7.4f,4.4f).cuboid(-3.7f,5.2f,2.1f,7.4f,1.6f,4.4f).uv(0,24).cuboid(-2.2f,1.2f,3.5f,1.8f,1.3f,1.2f).cuboid(.4f,1.2f,3.5f,1.8f,1.3f,1.2f);root.addChild("giftPack",b,ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(32,24).cuboid(-3.6f,-10.6f,-.6f,1,2.8f,1).cuboid(-5.4f,-12.2f,-.6f,2.8f,.9f,1).cuboid(-5.6f,-14.4f,-.6f,.9f,2.4f,1).cuboid(-3.9f,-13.4f,-.6f,.9f,1.6f,1).cuboid(2.6f,-10.6f,-.6f,1,2.8f,1).cuboid(2.6f,-12.2f,-.6f,2.8f,.9f,1).cuboid(4.7f,-14.4f,-.6f,.9f,2.4f,1).cuboid(3,-13.4f,-.6f,.9f,1.6f,1);root.addChild("reindeer",b,ModelTransform.NONE);root.addChild("reindeerNose",ModelPartBuilder.create().uv(0,0).cuboid(-.75f,-3.2f,-5.1f,1.5f,1.4f,1.1f),ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(40,0).cuboid(-3.2f,6.2f,2.4f,6.4f,2.6f,2.8f).cuboid(-2.5f,3.8f,2.6f,5,2.6f,2.4f).cuboid(-1.8f,1.6f,2.8f,3.6f,2.4f,2).cuboid(-1.1f,-.2f,3,2.2f,2,1.6f).uv(32,24).cuboid(-.6f,8.8f,3.3f,1.2f,1.6f,1.2f);root.addChild("treePack",b,ModelTransform.NONE);root.addChild("treeStar",ModelPartBuilder.create().uv(16,56).cuboid(-.8f,-1.7f,3.3f,1.6f,1.6f,.9f),ModelTransform.NONE);
  b=ModelPartBuilder.create().uv(32,56).cuboid(-4.2f,1.2f,2.05f,8.4f,.45f,.5f).cuboid(-4.2f,1.2f,-2.55f,8.4f,.45f,.5f);root.addChild("garland",b,ModelTransform.NONE);for(int i=0;i<10;i++){float bx=-3.6f+(i%5)*1.8f,bz=i<5?2.3f:-2.85f,by=1.65f+((i%2)==0?.35f:0);root.addChild("bulb"+i,ModelPartBuilder.create().uv(0,56).cuboid(bx-.4f,by,bz,.8f,1.05f,.6f),ModelTransform.NONE);}b=ModelPartBuilder.create().uv(32,40).cuboid(-4.4f,-.4f,-2.5f,8.8f,1.7f,5).uv(32,48).cuboid(1.2f,1.1f,-2.85f,2,5.5f,.7f).cuboid(1.6f,6.4f,-2.9f,1.6f,1.2f,.8f);root.addChild("scarf",b,ModelTransform.NONE);
  root.addChild("headphones",ModelPartBuilder.create().uv(0,0).cuboid(-4.9f,-7.5f,-1.7f,1.3f,4.5f,3.4f).cuboid(3.6f,-7.5f,-1.7f,1.3f,4.5f,3.4f).cuboid(-4.7f,-9.2f,-1,9.4f,1.2f,2),ModelTransform.NONE);
  root.addChild("wizard",ModelPartBuilder.create().uv(0,0).cuboid(-6,-8.6f,-6,12,.8f,12).cuboid(-3.8f,-11.5f,-3.8f,7.6f,3,7.6f).cuboid(-2.7f,-14,-2.7f,5.4f,2.6f,5.4f).cuboid(-1.6f,-16,-1.6f,3.2f,2,3.2f).cuboid(-.6f,-17.4f,-.6f,1.2f,1.4f,1.2f),ModelTransform.NONE);
  root.addChild("creeperPack",ModelPartBuilder.create().uv(0,0).cuboid(-3.5f,2.5f,2.4f,7,8,3.4f),ModelTransform.NONE);
  root.addChild("creeperFace",ModelPartBuilder.create().uv(0,0).cuboid(-2.4f,4,5.8f,1.6f,1.6f,.2f).cuboid(.8f,4,5.8f,1.6f,1.6f,.2f).cuboid(-.8f,5.6f,5.8f,1.6f,2.5f,.2f).cuboid(-2,6.8f,5.8f,1.2f,2,.2f).cuboid(.8f,6.8f,5.8f,1.2f,2,.2f),ModelTransform.NONE);
  root.addChild("beePack",ModelPartBuilder.create().uv(0,0).cuboid(-3.5f,3,2.5f,7,5,4).cuboid(-2,1.8f,4,.7f,1.2f,.7f).cuboid(1.3f,1.8f,4,.7f,1.2f,.7f),ModelTransform.NONE);
  root.addChild("beeStripes",ModelPartBuilder.create().uv(0,0).cuboid(-3.6f,3,3.5f,7.2f,5,1).cuboid(-3.6f,3,5.4f,7.2f,5,.8f).cuboid(-2.4f,4.2f,6.5f,1.2f,1.2f,.2f).cuboid(1.2f,4.2f,6.5f,1.2f,1.2f,.2f),ModelTransform.NONE);
  root.addChild("beeWings",ModelPartBuilder.create().uv(0,0).cuboid(-5,1.9f,3.2f,4, .35f,3).cuboid(1,1.9f,3.2f,4,.35f,3),ModelTransform.NONE);
  root.addChild("snowCrown",ModelPartBuilder.create().uv(0,0).cuboid(-4.5f,-9,-4.5f,9,1.2f,9).cuboid(-4.4f,-11.1f,-4.3f,1.3f,2.2f,1.3f).cuboid(3.1f,-11.1f,-4.3f,1.3f,2.2f,1.3f).cuboid(-4.4f,-11.1f,3,1.3f,2.2f,1.3f).cuboid(3.1f,-11.1f,3,1.3f,2.2f,1.3f).cuboid(-.8f,-12,-4.6f,1.6f,3,1.3f),ModelTransform.NONE);
  root.addChild("elfHat",ModelPartBuilder.create().uv(0,0).cuboid(-4.2f,-10.4f,-4.2f,8.4f,2.2f,8.4f).cuboid(-3,-12.2f,-3,6,2,6).cuboid(-1.7f,-13.9f,-1.6f,3.6f,1.9f,3.6f).cuboid(.1f,-15,-.3f,2.2f,1.4f,2.2f),ModelTransform.NONE);
  root.addChild("elfTrim",ModelPartBuilder.create().uv(0,0).cuboid(-4.6f,-9,-4.6f,9.2f,1.3f,9.2f).cuboid(1.5f,-15.3f,.9f,1.5f,1.5f,1.5f),ModelTransform.NONE);
  root.addChild("snowmanTop",ModelPartBuilder.create().uv(0,0).cuboid(-2.4f,-12.7f,-2.4f,4.8f,4.6f,4.8f).cuboid(-1.8f,-16,-1.8f,3.6f,3.4f,3.6f),ModelTransform.NONE);
  root.addChild("snowmanTopFace",ModelPartBuilder.create().uv(0,0).cuboid(-1.2f,-14.9f,-2.02f,.65f,.65f,.25f).cuboid(.55f,-14.9f,-2.02f,.65f,.65f,.25f).cuboid(-.7f,-11.3f,-2.65f,1.4f,1.4f,.3f).cuboid(-2.1f,-16.7f,-2.1f,4.2f,.75f,4.2f).cuboid(-1.3f,-18,-1.3f,2.6f,1.4f,2.6f),ModelTransform.NONE);
  root.addChild("snowmanPack",ModelPartBuilder.create().uv(0,0).cuboid(-3.3f,5,2.6f,6.6f,5.5f,4.5f).cuboid(-2.4f,1,3,4.8f,4.2f,3.8f),ModelTransform.NONE);
  root.addChild("snowmanFace",ModelPartBuilder.create().uv(0,0).cuboid(-1.6f,2,6.8f,.8f,.8f,.25f).cuboid(.8f,2,6.8f,.8f,.8f,.25f).cuboid(-.5f,6.4f,7.1f,1,1,.25f).cuboid(-.5f,8.2f,7.1f,1,1,.25f),ModelTransform.NONE);
  root.addChild("sleighPack",ModelPartBuilder.create().uv(0,0).cuboid(-3.2f,5,2.5f,6.4f,1.4f,4.4f).cuboid(-3.8f,3,2.5f,.7f,2.2f,4.4f).cuboid(3.1f,3,2.5f,.7f,2.2f,4.4f).cuboid(-3.8f,7.2f,2.1f,.9f,.8f,5.6f).cuboid(2.9f,7.2f,2.1f,.9f,.8f,5.6f).cuboid(-3.8f,6.1f,7.2f,.9f,1.5f,.9f).cuboid(2.9f,6.1f,7.2f,.9f,1.5f,.9f).cuboid(-2,1.8f,3.2f,4,3.3f,3.2f),ModelTransform.NONE);
  root.addChild("bellPack",ModelPartBuilder.create().uv(0,0).cuboid(-3.8f,3,2.5f,3.4f,3.5f,3.4f).cuboid(.4f,3,2.5f,3.4f,3.5f,3.4f).cuboid(-4.2f,6,2.1f,4.2f,.8f,4.2f).cuboid(0,6,2.1f,4.2f,.8f,4.2f).cuboid(-2.9f,1.8f,3.4f,1.8f,1.3f,1.8f).cuboid(1.1f,1.8f,3.4f,1.8f,1.3f,1.8f),ModelTransform.NONE);
  root.addChild("bellClappers",ModelPartBuilder.create().uv(0,0).cuboid(-2.7f,6.6f,3.5f,1.3f,1.1f,1.3f).cuboid(1.4f,6.6f,3.5f,1.3f,1.1f,1.3f),ModelTransform.NONE);
  root.addChild("coat",ModelPartBuilder.create().uv(0,0)
   .cuboid(-4.6f,.1f,-2.65f,9.2f,10.4f,.55f)
   .cuboid(-4.6f,.1f,2.1f,9.2f,11.5f,.55f)
   .cuboid(-4.6f,.1f,-2.1f,.55f,11.5f,4.2f)
   .cuboid(4.05f,.1f,-2.1f,.55f,11.5f,4.2f)
   .cuboid(-3.7f,7.4f,-3,2.5f,2.1f,.4f)
   .cuboid(1.2f,7.4f,-3,2.5f,2.1f,.4f),ModelTransform.NONE);
  root.addChild("coatTrim",ModelPartBuilder.create().uv(0,0)
   .cuboid(-4.7f,-.75f,-2.75f,9.4f,1.4f,.65f)
   .cuboid(-4.7f,-.75f,2.1f,9.4f,1.4f,.65f)
   .cuboid(-4.7f,-.75f,-2.1f,.65f,1.4f,4.2f)
   .cuboid(4.05f,-.75f,-2.1f,.65f,1.4f,4.2f)
   .cuboid(-.12f,.8f,-2.8f,.24f,9.5f,.15f),ModelTransform.NONE);
  root.addChild("scarfTail",ModelPartBuilder.create().uv(0,0).cuboid(1.4f,1,-3.05f,1.8f,6.5f,.5f),ModelTransform.NONE);
  ModelPart model=TexturedModelData.of(d,64,64).createModel();coat=model.getChild("coat");coatTrim=model.getChild("coatTrim");scarfTail=model.getChild("scarfTail");snowCrown=model.getChild("snowCrown");elfHat=model.getChild("elfHat");elfTrim=model.getChild("elfTrim");snowmanTop=model.getChild("snowmanTop");snowmanTopFace=model.getChild("snowmanTopFace");snowmanPack=model.getChild("snowmanPack");snowmanFace=model.getChild("snowmanFace");sleighPack=model.getChild("sleighPack");bellPack=model.getChild("bellPack");bellClappers=model.getChild("bellClappers");headphones=model.getChild("headphones");wizard=model.getChild("wizard");creeperPack=model.getChild("creeperPack");creeperFace=model.getChild("creeperFace");beePack=model.getChild("beePack");beeStripes=model.getChild("beeStripes");beeWings=model.getChild("beeWings");cap=model.getChild("cap");crown=model.getChild("crown");wreath=model.getChild("wreath");hat=model.getChild("hat");glasses=model.getChild("glasses");backpack=model.getChild("backpack");crystal=model.getChild("crystal");catEars=model.getChild("catEars");bunnyEars=model.getChild("bunnyEars");miniPack=model.getChild("miniPack");horns=model.getChild("horns");beanie=model.getChild("beanie");goggles=model.getChild("goggles");techPack=model.getChild("techPack");santaHat=model.getChild("santaHat");giftPack=model.getChild("giftPack");reindeer=model.getChild("reindeer");treePack=model.getChild("treePack");garland=model.getChild("garland");reindeerNose=model.getChild("reindeerNose");treeStar=model.getChild("treeStar");scarf=model.getChild("scarf");for(int i=0;i<bulbs.length;i++)bulbs[i]=model.getChild("bulb"+i);
 }
 private void draw(ModelPart part,Identifier tex,MatrixStack m,VertexConsumerProvider v,int light){part.render(m,v.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)),light,OverlayTexture.DEFAULT_UV);}
 private void tint(ModelPart part,MatrixStack m,VertexConsumerProvider v,int light,int color){part.render(m,v.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE)),light,OverlayTexture.DEFAULT_UV,color);}
 private void glow(ModelPart part,MatrixStack m,VertexConsumerProvider v,int color){part.render(m,v.getBuffer(RenderLayer.getEntityCutoutNoCull(XMAS)),FULL_BRIGHT,OverlayTexture.DEFAULT_UV,color);}
 private void drawBulbs(MatrixStack m,VertexConsumerProvider v){long t=System.currentTimeMillis();for(int i=0;i<bulbs.length;i++){int c=LIGHTS[(int)((i+t/450)%LIGHTS.length)];float k=.55f+.45f*(float)Math.sin(t/260.0+i*1.3);glow(bulbs[i],m,v,shade(c,k));}}
 private static int shade(int c,float k){int r=(int)(((c>>16)&255)*k),g=(int)(((c>>8)&255)*k),bl=(int)((c&255)*k);return 0xff000000|(r<<16)|(g<<8)|bl;}
 @Override public void render(MatrixStack m,VertexConsumerProvider v,int light,PlayerEntityRenderState state,float yaw,float pitch){var mc=MinecraftClient.getInstance();var c=ModuleManager.get(Cosmetics.class);if(mc.player==null||state.id!=mc.player.getId()||state.invisible||state.spectator||c==null||!c.isEnabled())return;
  m.push();try{getContextModel().head.rotate(m);switch(c.head()){case "Снежная корона"->tint(snowCrown,m,v,light,0xffd5f5ff);case "Колпак эльфа"->{tint(elfHat,m,v,light,0xff368968);tint(elfTrim,m,v,light,0xffffe9cb);}case "Снеговик на голове"->{tint(snowmanTop,m,v,light,0xfff2fbff);tint(snowmanTopFace,m,v,light,0xff28384a);}case "Наушники"->draw(headphones,DARK,m,v,light);case "Шляпа мага"->draw(wizard,PURPLE,m,v,light);case "Кепка"->draw(cap,CLOTH,m,v,light);case "Корона"->draw(crown,GOLD,m,v,light);case "Венок"->draw(wreath,LEAF,m,v,light);case "Шляпа"->draw(hat,DARK,m,v,light);case "Кошачьи ушки"->draw(catEars,DARK,m,v,light);case "Кроличьи ушки"->draw(bunnyEars,PURPLE,m,v,light);case "Рожки"->draw(horns,DARK,m,v,light);case "Рожки оленя"->{draw(reindeer,XMAS,m,v,light);glow(reindeerNose,m,v,0xffff3b3b);}case "Шапка"->draw(beanie,CLOTH,m,v,light);case "Шапка Санты"->draw(santaHat,XMAS,m,v,light);}if(c.glasses().equals("Защитные"))draw(goggles,GOLD,m,v,light);else if(!c.glasses().equals("Нет"))draw(glasses,c.glasses().equals("Тёмные")?DARK:PURPLE,m,v,light);}finally{m.pop();}
  m.push();try{getContextModel().body.rotate(m);
   if(!c.coat().equals("Нет")){int base=c.coat().equals("Дождевик: Лёд")?0xff81b7d0:c.coat().equals("Парка: Север")?0xff34485f:0xff202b38;
    tint(coat,m,v,light,base);tint(coatTrim,m,v,light,c.coat().equals("Парка: Север")?0xffe4e7df:0xffb5d9ef);
   }
   switch(c.backpack()){case "Снеговик-рюкзак"->{tint(snowmanPack,m,v,light,0xffedf8ff);tint(snowmanFace,m,v,light,0xff28384a);}case "Праздничные сани"->tint(sleighPack,m,v,light,0xffbb5862);case "Колокольчики"->{tint(bellPack,m,v,light,0xffffd785);tint(bellClappers,m,v,light,0xff775024);}case "Крипер-рюкзак"->{tint(creeperPack,m,v,light,0xff65b94a);tint(creeperFace,m,v,light,0xff142517);}case "Пчела"->{tint(beePack,m,v,light,0xffffce45);tint(beeStripes,m,v,light,0xff352b21);tint(beeWings,m,v,light,0xffdcf7ff);}case "Классический"->draw(backpack,CLOTH,m,v,light);case "Кристалл"->draw(crystal,PURPLE,m,v,light);case "Мини-рюкзак"->draw(miniPack,CLOTH,m,v,light);case "Техно"->draw(techPack,DARK,m,v,light);case "Подарок"->draw(giftPack,XMAS,m,v,light);case "Мини-ёлка"->{draw(treePack,XMAS,m,v,light);glow(treeStar,m,v,0xffffe27a);}case "Гирлянда"->{draw(garland,XMAS,m,v,light);drawBulbs(m,v);}case "Шарф"->draw(scarf,XMAS,m,v,light);case "Шарф: Север"->{tint(scarf,m,v,light,0xff92bddc);m.push();try{m.translate(.13f,.06f,-.18f);m.multiply(new org.joml.Quaternionf().rotateX((float)Math.sin(state.age*.065f)*.08f));m.translate(-.13f,-.06f,.18f);tint(scarfTail,m,v,light,0xffbfdced);}finally{m.pop();}}}}finally{m.pop();}
 }
}
