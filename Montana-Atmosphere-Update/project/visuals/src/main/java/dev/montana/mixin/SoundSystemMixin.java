package dev.montana.mixin;
import dev.montana.modules.ArchiveSounds;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {
 @ModifyVariable(method="play(Lnet/minecraft/client/sound/SoundInstance;)V",at=@At("HEAD"),argsOnly=true)
 private SoundInstance montana$archiveSounds(SoundInstance original){return dev.montana.modules.SoundEffects.apply(ArchiveSounds.remap(original));}
}
