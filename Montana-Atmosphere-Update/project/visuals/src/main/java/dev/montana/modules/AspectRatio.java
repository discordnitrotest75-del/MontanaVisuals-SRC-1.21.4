package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
public final class AspectRatio extends Module {
 public static AspectRatio I;
 private final NumberSetting ratio=num("Соотношение сторон",0.5,3.5,0.01,1.78);
 public AspectRatio(){super("Aspect Ratio","Настраиваемая пропорция изображения",Category.VISUALS,"monitor"); I=this;}
 public static void apply(Matrix4f matrix){if(I==null||!I.isEnabled())return;var w=MinecraftClient.getInstance().getWindow();if(w.getFramebufferHeight()>0)matrix.m00(matrix.m00()*((float)w.getFramebufferWidth()/w.getFramebufferHeight())/I.ratio.f());}
}
