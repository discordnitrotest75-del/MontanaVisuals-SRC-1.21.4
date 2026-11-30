package dev.montana.modules;
import dev.montana.core.Category;
import dev.montana.core.*;
import dev.montana.core.Module;
import dev.montana.hud.Notifications;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import java.nio.file.Files;
import java.nio.file.Path;
/** Complementary Reimagined распространяется автором отдельно; Iris устанавливается отдельно. */
public final class ShaderPackModule extends Module {
 public static ShaderPackModule I;
 private final BoolSetting post=bool("Montana Post",false);
 private final NumberSetting bloom=num("Bloom",0,2,.05,.25),vignette=num("Виньетка",0,1,.05,.15),saturation=num("Насыщенность",0,2,.05,1),contrast=num("Контраст",.5,2,.05,1),warmth=num("Теплота",-1,1,.05,0),grain=num("Зерно",0,1,.05,0),sharpen=num("Резкость",0,2,.05,0);
 private static net.minecraft.client.gl.SimpleFramebuffer copy;
 public ShaderPackModule(){super("Shaders","Complementary Reimagined и меню Iris",Category.VISUALS,"sun");I=this;button("Скачать Complementary",this::download);button("Открыть меню Iris",this::openIris);}
 public static void renderPost(){var s=I;var mc=MinecraftClient.getInstance();if(s==null||!s.isEnabled()||!s.post.on()||mc.world==null||dev.montana.render.Shaders.program(dev.montana.render.Shaders.POST)==null)return;
  var main=mc.getFramebuffer();int w=main.textureWidth,h=main.textureHeight;if(w<1||h<1)return;
  try{if(copy==null)copy=new net.minecraft.client.gl.SimpleFramebuffer(w,h,false);else if(copy.textureWidth!=w||copy.textureHeight!=h)copy.resize(w,h);
   com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,main.fbo);com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER,copy.fbo);
   com.mojang.blaze3d.platform.GlStateManager._glBlitFrameBuffer(0,0,w,h,0,0,w,h,org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT,org.lwjgl.opengl.GL11.GL_NEAREST);main.beginWrite(true);
   dev.montana.fx.ScreenPass.draw(copy.getColorAttachment(),dev.montana.render.Shaders.POST,p->{dev.montana.render.Shaders.set(p,"PostA",s.bloom.f(),s.vignette.f(),s.saturation.f(),s.contrast.f());dev.montana.render.Shaders.set(p,"PostB",s.warmth.f(),s.grain.f(),s.sharpen.f(),dev.montana.Montana.time());dev.montana.render.Shaders.set(p,"TexelSize",1f/w,1f/h);});
  }finally{main.beginWrite(true);}
 }
 private void download(){try{net.minecraft.util.Util.getOperatingSystem().open("https://modrinth.com/shader/complementary-reimagined");Notifications.add("Скачайте архив и поместите его в папку shaderpacks");}catch(Exception e){dev.montana.Montana.LOG.warn("Could not open Complementary page",e);Notifications.add("Откройте modrinth.com/shader/complementary-reimagined");}}
 private void openIris(){var mc=MinecraftClient.getInstance();if(!FabricLoader.getInstance().isModLoaded("iris")){Notifications.add("Установите Iris и Sodium для Minecraft 1.21.4");return;}try{Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");Object instance=api.getMethod("getInstance").invoke(null);Object screen=api.getMethod("openMainIrisScreenObj",Object.class).invoke(instance,mc.currentScreen);if(screen instanceof Screen target)mc.execute(()->mc.setScreen(target));else Notifications.add("Не удалось открыть меню Iris");}catch(Exception e){dev.montana.Montana.LOG.warn("Iris menu unavailable",e);Notifications.add("Не удалось открыть меню Iris");}}
}
