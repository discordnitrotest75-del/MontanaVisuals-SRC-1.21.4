package dev.montana.mixin;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(GameRenderer.class) public interface GameRendererInvoker {
 @Invoker("renderHand") void montana$renderHand(Camera camera,float delta,Matrix4f projection);
}
