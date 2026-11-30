package dev.montana.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
@Mixin(HandledScreen.class)
public abstract class ItemScrollerMixin<T extends ScreenHandler> {
 @Shadow protected Slot focusedSlot;
 @Shadow @Final protected T handler;
 @Inject(method="render",at=@At("TAIL"))
 private void montana$scroll(DrawContext c,int mx,int my,float d,CallbackInfo ci){dev.montana.modules.ItemScroller.onFrame(handler,focusedSlot);}
}
