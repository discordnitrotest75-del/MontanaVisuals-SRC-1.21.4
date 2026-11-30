package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.ScreenPass;
import dev.montana.mixin.GameRendererInvoker;
import dev.montana.render.Shaders;
import dev.montana.util.Compat;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.ClientPlayerEntity;
import java.lang.reflect.Field;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.Camera;
import org.joml.Matrix4f;

/** First-person hand isolation and screen-space outline. */
public final class HandFx extends Module {
 public static HandFx I;
 private final ModeSetting style=mode("Шейдер руки","Контур","Контур","Неон","Галактика","Полосы");
 private final ColorSetting color=color("Цвет эффекта",ColorSetting.Mode.CUSTOM,0xffb965ff);
 private final NumberSetting glow=num("Свечение",0,2,.1,1),mix=num("Сила шейдера",0,1,.05,.7);
 private static SimpleFramebuffer hand; private static boolean capture;
 private static boolean irisChecked,irisAvailable; private static Object irisHand; private static Field irisSolid,irisActive;
 private boolean warnedIris;
 private static boolean irisAvailable(){
  if(irisChecked)return irisAvailable;irisChecked=true;
  try {Class<?> c=Class.forName("net.irisshaders.iris.pathways.HandRenderer");irisHand=c.getField("INSTANCE").get(null);irisSolid=c.getDeclaredField("renderingSolid");irisActive=c.getDeclaredField("ACTIVE");irisSolid.setAccessible(true);irisActive.setAccessible(true);irisAvailable=true;}
  catch(ReflectiveOperationException|SecurityException e){dev.montana.Montana.LOG.warn("Iris hand capture is unavailable",e);}
  return irisAvailable;
 }
 public static void renderIrisMask(HeldItemRenderer renderer,float delta,MatrixStack matrices,VertexConsumerProvider.Immediate buffers,ClientPlayerEntity player,int light){
  if(!irisAvailable())return;
  try {boolean oldSolid=irisSolid.getBoolean(irisHand),oldActive=irisActive.getBoolean(irisHand);
   try {irisActive.setBoolean(irisHand,true);irisSolid.setBoolean(irisHand,true);renderer.renderItem(delta,matrices,buffers,player,light);irisSolid.setBoolean(irisHand,false);renderer.renderItem(delta,matrices,buffers,player,light);}
   finally {irisSolid.setBoolean(irisHand,oldSolid);irisActive.setBoolean(irisHand,oldActive);}
  }catch(IllegalAccessException e){irisAvailable=false;dev.montana.Montana.LOG.warn("Iris hand capture failed",e);}
 }
 public static net.minecraft.client.gl.Framebuffer captureTarget(){return capture?hand:null;}
 public static boolean capturing(){return capture;}
 public HandFx(){super("HandFx","Контур и шейдер для руки и предмета",Category.VISUALS,"hand");I=this;}
 public static void render(GameRendererInvoker renderer,Camera camera,float delta,Matrix4f projection){
  var s=I;var mc=MinecraftClient.getInstance();
  if(s==null||!s.isEnabled()||Shaders.program(Shaders.HANDFX)==null){renderer.montana$renderHand(camera,delta,projection);return;}
  if(Compat.shaderPackActive()&&!irisAvailable()){
   if(!s.warnedIris){s.warnedIris=true;dev.montana.hud.Notifications.add("HandFx: эта версия Iris не поддерживает захват руки.");}
   renderer.montana$renderHand(camera,delta,projection);return;
  }
  s.warnedIris=false;
  var main=mc.getFramebuffer();int w=main.textureWidth,h=main.textureHeight;
  if(w<=0||h<=0){renderer.montana$renderHand(camera,delta,projection);return;}
  try{if(hand==null)hand=new SimpleFramebuffer(w,h,true);else if(hand.textureWidth!=w||hand.textureHeight!=h)hand.resize(w,h);hand.setClearColor(0,0,0,0);hand.clear();hand.beginWrite(true);com.mojang.blaze3d.systems.RenderSystem.colorMask(true,true,true,true);
  }catch(Throwable e){main.beginWrite(true);dev.montana.Montana.LOG.warn("HandFx unavailable",e);renderer.montana$renderHand(camera,delta,projection);return;}
  try{capture=true;renderer.montana$renderHand(camera,delta,projection);}finally{capture=false;main.beginWrite(true);}
  ScreenPass.draw(hand.getColorAttachment(),Shaders.HANDFX,p->{Shaders.set(p,"HandParams",dev.montana.Montana.time(),s.style.index(),s.glow.f(),s.mix.f());Shaders.set(p,"TexelSize",1f/w,1f/h);Shaders.setColor(p,"HandColor",s.color.get());});
 }
}
