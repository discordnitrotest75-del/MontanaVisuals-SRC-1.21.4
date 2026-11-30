package dev.montana.mixin.winter;

import dev.montana.fx.WinterWorld;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Footsteps crunch on the winter-world snow. Client side only, the server keeps its own sounds. */
@Mixin(Entity.class)
public abstract class EntitySnowStepMixin {
    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true, require = 0)
    private void montana$snowStep(BlockPos pos, BlockState state, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.isSilent() || !self.getWorld().isClient() || !WinterWorld.snowOn(self.getWorld(), pos)) return;
        BlockSoundGroup snow = BlockSoundGroup.SNOW;
        self.playSound(snow.getStepSound(), snow.getVolume() * 0.15f, snow.getPitch());
        ci.cancel();
    }
}
