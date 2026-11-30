package dev.montana.mixin.winter;

import dev.montana.fx.WinterWorld;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sodium marks sections that contain only air as empty and never meshes them. With the winter world on,
 * the air section right above terrain is still meshed: it holds the snow lying on the top block row of
 * the section below.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class SodiumSectionManagerMixin {
    @Redirect(method = "onSectionAdded(III)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_8497(II)Lnet/minecraft/class_2818;", remap = false), remap = false, require = 0)
    private WorldChunk montana$trackChunk(ClientWorld world, int x, int z) {
        WorldChunk chunk = world.getChunk(x, z);
        WinterWorld.track(chunk);
        return chunk;
    }

    @Redirect(method = "onSectionAdded(III)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_2826;method_38292()Z", remap = false), remap = false, require = 0)
    private boolean montana$keepSkySection(ChunkSection section) {
        return WinterWorld.skipEmpty(section);
    }
}
