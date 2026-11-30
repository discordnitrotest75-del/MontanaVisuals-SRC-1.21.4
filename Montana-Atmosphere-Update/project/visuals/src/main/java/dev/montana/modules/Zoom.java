package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
/** Client-only FOV zoom, with a frame-rate independent entry and exit. */
public final class Zoom extends Module {
 public static Zoom I;
 private final NumberSetting factor=num("Приближение",1.2,8,.1,3).suffix("x"),duration=num("Длительность перехода",.05,1,.05,.25).suffix("с");
 private final BoolSetting smooth=bool("Плавный переход",true);
 private float progress;
 public Zoom(){super("Zoom","Плавное приближение камеры",Category.UTILITIES,"search");I=this;bind.set(GLFW.GLFW_KEY_C);bind.hold=true;duration.visibleIf(smooth::on);}
 public static void frame(){if(I==null)return;var mc=MinecraftClient.getInstance();if(mc.player==null||mc.world==null){I.progress=0;return;}float target=I.isEnabled()?1:0;if(!I.smooth.on())I.progress=target;else{float step=dev.montana.render.Anim.dt()/I.duration.f();I.progress=Math.max(0,Math.min(1,I.progress+(target>0?step:-step)));}}
 public static float apply(float fov){if(I==null||I.progress<=0)return fov;float t=I.progress*I.progress*(3-2*I.progress);return fov*(1-t*(1-1/I.factor.f()));}
}
