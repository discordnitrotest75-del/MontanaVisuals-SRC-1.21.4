package dev.montana.modules;

import dev.montana.core.Category;
import dev.montana.core.Module;
import net.minecraft.client.MinecraftClient;

/** Vanilla sprint input helper; it does not alter movement packets or add speed. */
public final class ToggleSprint extends Module {
    private boolean forcedSprint;

    public ToggleSprint() {
        super("Toggle Sprint", "Автоматически удерживает обычный спринт при движении вперёд", Category.UTILITIES, "footprints");
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        var player = mc.player;
        if (player == null) {
            forcedSprint = false;
            return;
        }

        boolean canUseVanillaSprint = mc.currentScreen == null
                && mc.options.forwardKey.isPressed()
                && !player.isSneaking()
                && !player.horizontalCollision
                && !player.isUsingItem()
                && !player.hasVehicle()
                && player.getHungerManager().getFoodLevel() > 6;

        if (canUseVanillaSprint) {
            player.setSprinting(true);
            forcedSprint = true;
        } else {
            releaseForcedSprint(player, mc);
        }
    }

    @Override
    public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) releaseForcedSprint(mc.player, mc);
        else forcedSprint = false;
    }

    private void releaseForcedSprint(net.minecraft.client.network.ClientPlayerEntity player, MinecraftClient mc) {
        if (forcedSprint && !mc.options.sprintKey.isPressed()) player.setSprinting(false);
        forcedSprint = false;
    }
}