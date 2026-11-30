package dev.montana.mixin;

import net.minecraft.client.sound.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Base values are available before Minecraft resolves a concrete sound. */
@Mixin(AbstractSoundInstance.class)
public interface AbstractSoundInstanceAccessor {
    @Accessor("volume") float montana$getBaseVolume();
    @Accessor("pitch") float montana$getBasePitch();
    @Accessor("volume") void montana$setBaseVolume(float volume);
}
