package dev.montana.mixin.winter;

import dev.montana.fx.WinterWorld;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.World;
import net.minecraft.world.biome.ColorResolver;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sodium's chunk-mesh copy of the world. The winter-world snow is injected here, so it becomes part of
 * the chunk meshes and never touches the real client world. Targets use intermediary names
 * (remap = false) because Sodium is an optional dependency.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class SodiumLevelSliceMixin {
    @Unique private boolean montana$nested;

    @Inject(method = "getBlockState(III)Lnet/minecraft/class_2680;", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void montana$winterBlock(int x, int y, int z, CallbackInfoReturnable<BlockState> cir) {
        if (!WinterWorld.active || montana$nested) return;
        montana$nested = true;
        try {
            BlockState snowy = WinterWorld.adjust((BlockRenderView) (Object) this, x, y, z, cir.getReturnValue());
            if (snowy != null) cir.setReturnValue(snowy);
        } finally {
            montana$nested = false;
        }
    }

    @Inject(method = "method_23752(Lnet/minecraft/class_2338;Lnet/minecraft/class_6539;)I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void montana$winterTint(BlockPos pos, ColorResolver resolver, CallbackInfoReturnable<Integer> cir) {
        int color = WinterWorld.tint(resolver);
        if (color != -1) cir.setReturnValue(color);
    }

    @Redirect(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1937;method_8497(II)Lnet/minecraft/class_2818;", remap = false), remap = false, require = 0)
    private static WorldChunk montana$trackChunk(World world, int x, int z) {
        WorldChunk chunk = world.getChunk(x, z);
        WinterWorld.track(chunk);
        return chunk;
    }

    @Redirect(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_2826;method_38292()Z", remap = false), remap = false, require = 0)
    private static boolean montana$keepSkySection(ChunkSection section) {
        return WinterWorld.skipEmpty(section);
    }
}
