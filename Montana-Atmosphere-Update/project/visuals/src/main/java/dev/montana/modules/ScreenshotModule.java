package dev.montana.modules;
import dev.montana.core.*;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import org.lwjgl.glfw.GLFW;
/** F2 uses the same saved PNG for disk and desktop image clipboard. */
public final class ScreenshotModule extends Module {
 public static ScreenshotModule I;
 private final BoolSetting clipboard=bool("Копировать изображение в буфер",true);
 private final KeySetting screenshotKey=key("Клавиша скриншота",GLFW.GLFW_KEY_F2);
 public ScreenshotModule(){super("Screenshot","Скриншот в screenshots и сразу в буфер обмена",Category.UTILITIES,"image");I=this;setEnabledSilent(true);}
 public static boolean copyEnabled(){return I!=null&&I.isEnabled()&&I.clipboard.on();}
 private void take(){var mc=MinecraftClient.getInstance();ScreenshotRecorder.saveScreenshot(mc.runDirectory,mc.getFramebuffer(),message->mc.execute(()->{if(mc.inGameHud!=null)mc.inGameHud.getChatHud().addMessage(message);}));}
 @Override public boolean onKey(int key,int action){if(key==screenshotKey.get()&&action==GLFW.GLFW_PRESS){take();return true;}return false;}
 @Override public boolean onMouse(int button,int action){if((-100-button)==screenshotKey.get()&&action==GLFW.GLFW_PRESS){take();return true;}return false;}
}
