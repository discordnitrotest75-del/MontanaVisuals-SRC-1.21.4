package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.resource.metadata.TextureResourceMetadata;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.TextureContents;
import net.minecraft.resource.ResourceManager;
import java.io.InputStream;
/** "Montana Visuals" logo on the loading screen instead of Mojang Studios. */
@Mixin(targets="net.minecraft.client.gui.screen.SplashOverlay$LogoTexture")
public abstract class SplashLogoMixin {
 @Inject(method="loadContents",at=@At("HEAD"),cancellable=true)
 private void montana$logo(ResourceManager rm,CallbackInfoReturnable<TextureContents> cir){
  try(InputStream in=dev.montana.Montana.class.getResourceAsStream("/assets/montana/textures/gui/splash_logo.png")){
   if(in!=null)cir.setReturnValue(new TextureContents(NativeImage.read(in),new TextureResourceMetadata(true,true)));
  }catch(Exception ignored){}
 }
}
