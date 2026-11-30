package dev.montana.mixin;
import dev.montana.modules.ScreenshotModule;
import dev.montana.util.ScreenshotService;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.text.Text;
import java.io.File;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ScreenshotRecorder.class)
public abstract class ScreenshotClipboardMixin {
 @Inject(method="saveScreenshot(Ljava/io/File;Ljava/lang/String;Lnet/minecraft/client/gl/Framebuffer;Ljava/util/function/Consumer;)V",at=@At("HEAD"),cancellable=true)
 private static void montana$clipboard(File directory,String name,Framebuffer framebuffer,Consumer<Text> done,CallbackInfo ci){if(ScreenshotModule.copyEnabled()){ScreenshotService.capture(directory,name,framebuffer,done);ci.cancel();}}
}
