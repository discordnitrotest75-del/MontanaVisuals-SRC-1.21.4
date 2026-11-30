package dev.montana.modules;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.fx.ScreenPass;
import dev.montana.render.Shaders;
import dev.montana.util.Compat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** A temporal camera-motion trail applied to the world before rendering hands or HUD. */
public final class MotionBlur extends Module {
 public static MotionBlur I;
 private final NumberSetting strength=num("Сила размытия",0,1,.05,.5), sensitivity=num("Чувствительность",.1,3,.1,1), maxTrail=num("Макс. длина следа",.3,.95,.05,.86);
 private final dev.montana.core.BoolSetting movement=bool("Учитывать бег и полёт",false);
 private SimpleFramebuffer current,history;
 private Object world; private boolean valid; private long last; private float yaw,pitch; private Vec3d position;
 public MotionBlur(){super("Motion Blur","Мягкий след при движении камеры",Category.VISUALS,"wind");I=this;}
 @Override public void onDisable(){valid=false;world=null;}
 private static void copy(Framebuffer src,Framebuffer dst,int w,int h){
  GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,src.fbo);
  GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,dst.fbo);
  GlStateManager._glBlitFrameBuffer(0,0,w,h,0,0,w,h,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
 }
 public static void render(){
  var s=I;var mc=MinecraftClient.getInstance();
  if(s==null||!s.isEnabled()||mc.world==null||mc.player==null||mc.isPaused()||Shaders.program(Shaders.MOTIONBLUR)==null){if(s!=null)s.valid=false;return;}
  Framebuffer main=mc.getFramebuffer();int w=main.textureWidth,h=main.textureHeight;if(w<1||h<1)return;
  var camera=mc.gameRenderer.getCamera();long now=System.nanoTime();double dt=(now-s.last)*1e-9;
  float y=camera.getYaw(),p=camera.getPitch();Vec3d pos=camera.getPos();
  boolean reset=!s.valid||s.world!=mc.world||s.current==null||s.current.textureWidth!=w||s.current.textureHeight!=h||dt<=0||dt>.3||s.position==null||s.position.squaredDistanceTo(pos)>16;
  try {
   if(s.current==null){s.current=new SimpleFramebuffer(w,h,false);s.history=new SimpleFramebuffer(w,h,false);}
   else if(s.current.textureWidth!=w||s.current.textureHeight!=h){s.current.resize(w,h);s.history.resize(w,h);}
   float angle=(float)Math.hypot(MathHelper.wrapDegrees(y-s.yaw),p-s.pitch);
   float speed=reset?0:(angle+(s.movement.on()&&s.position!=null?(float)s.position.distanceTo(pos)*12f:0f))/(float)Math.max(dt,.001);
   float blend=reset?0:Math.min(s.maxTrail.f(),s.strength.f()*Math.min(1f,speed*s.sensitivity.f()/160f));
   if(blend>.001f){copy(main,s.current,w,h);main.beginWrite(true);RenderSystem.setShaderTexture(1,s.history.getColorAttachment());
    ScreenPass.draw(s.current.getColorAttachment(),Shaders.MOTIONBLUR,prog->Shaders.set(prog,"Trail",blend));}
   copy(main,s.history,w,h);s.valid=true;s.world=mc.world;s.last=now;s.yaw=y;s.pitch=p;s.position=pos;
  }catch(RuntimeException e){s.valid=false;dev.montana.Montana.LOG.warn("Motion Blur unavailable",e);}finally{main.beginWrite(true);}
 }
}
