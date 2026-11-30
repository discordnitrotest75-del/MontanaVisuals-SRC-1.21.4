package dev.montana.mixin;
import dev.montana.util.ItemStateAccess;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
@Mixin(ItemEntityRenderState.class) public abstract class ItemStateMixin implements ItemStateAccess {
 @Unique private boolean montana$ground;
 public void montana$setOnGround(boolean value){montana$ground=value;}
 public boolean montana$isOnGround(){return montana$ground;}
}
