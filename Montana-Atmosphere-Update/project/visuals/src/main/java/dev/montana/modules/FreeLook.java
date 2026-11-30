package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.render.Anim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
/** Temporary third-person orbit, with optional easing, without changing player rotation. */
public final class FreeLook extends Module {
 public static FreeLook I;
 private final BoolSetting smooth=bool("Плавная камера",true);
 private final NumberSetting duration=num("Длительность перехода",.1,1,.05,.3).suffix("с"),follow=num("Плавность обзора",4,30,1,16);
 private Perspective previous;private float yaw,pitch,viewYaw,viewPitch,returnYaw,returnPitch;
 private long start,returnStart;private boolean returning,fromFirst;
 public FreeLook(){super("Free Look","Свободный обзор с плавным переходом",Category.UTILITIES,"eye");I=this;bind.hold=true;duration.visibleIf(smooth::on);follow.visibleIf(smooth::on);}
 public void onEnable(){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){setEnabledSilent(false);return;}if(returning){finishReturn();}previous=mc.options.getPerspective();fromFirst=previous==Perspective.FIRST_PERSON;yaw=viewYaw=mc.player.getYaw();pitch=viewPitch=mc.player.getPitch();start=System.nanoTime();returning=false;mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);}
 public void onDisable(){var mc=MinecraftClient.getInstance();if(previous==null)return;if(smooth.on()&&fromFirst&&mc.player!=null&&mc.world!=null&&mc.options.getPerspective()==Perspective.THIRD_PERSON_BACK){returning=true;returnStart=System.nanoTime();returnYaw=viewYaw;returnPitch=viewPitch;}else finishReturn();}
 private void finishReturn(){var mc=MinecraftClient.getInstance();if(previous!=null&&mc.options.getPerspective()==Perspective.THIRD_PERSON_BACK)mc.options.setPerspective(previous);previous=null;returning=false;}
 public void onTick(){var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null)setEnabled(false);}
 private float phase(long when){return Math.max(0,Math.min(1,(System.nanoTime()-when)/(duration.f()*1e9f)));}
 public static void frame(){if(I==null)return;var mc=MinecraftClient.getInstance();if(I.returning){if(mc.player==null||mc.world==null||mc.options.getPerspective()!=Perspective.THIRD_PERSON_BACK||I.phase(I.returnStart)>=1)I.finishReturn();}else if(active()){
  float k=I.smooth.on()?1-(float)Math.exp(-I.follow.f()*Anim.dt()):1;
  I.viewYaw+=MathHelper.wrapDegrees(I.yaw-I.viewYaw)*k;I.viewPitch+=(I.pitch-I.viewPitch)*k;
 }}
 public static boolean active(){return I!=null&&I.isEnabled()&&MinecraftClient.getInstance().player!=null;}
 public static boolean cameraActive(){return active()||I!=null&&I.returning&&MinecraftClient.getInstance().player!=null;}
 public static void rotate(double dx,double dy){if(!active())return;I.yaw+=(float)(dx*.15);I.pitch=MathHelper.clamp(I.pitch+(float)(dy*.15),-90f,90f);}
 public static float yaw(){if(!I.returning)return I.viewYaw;var p=MinecraftClient.getInstance().player;float q=Anim.easeInOut(I.phase(I.returnStart));return I.returnYaw+MathHelper.wrapDegrees(p.getYaw()-I.returnYaw)*q;}
 public static float pitch(){if(!I.returning)return I.viewPitch;var p=MinecraftClient.getInstance().player;float q=Anim.easeInOut(I.phase(I.returnStart));return I.returnPitch+(p.getPitch()-I.returnPitch)*q;}
 public static float cameraDistance(float distance){if(I==null||!I.smooth.on()||!I.fromFirst)return distance;if(I.returning)return distance*(1-Anim.easeInOut(I.phase(I.returnStart)));if(active())return distance*Anim.easeOutCubic(I.phase(I.start));return distance;}
}
