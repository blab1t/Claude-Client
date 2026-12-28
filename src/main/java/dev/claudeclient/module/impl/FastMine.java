package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.MiningMath;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;

/** Breaks blocks in fewer ticks and shortens the pause before the next block. */
public final class FastMine extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 1.0, 2.0, 0.02).unit("x", 2),
            "How much faster blocks break. 1.00x is normal.");
    private final NumberSetting breakDelay = add(new NumberSetting("Break delay", 250, 0, 250, 50).unit("ms", 0),
            "Pause after breaking a block. 250ms is normal, 0ms is instant.");

    private final Field progressField = ReflectionHelper.findField(PlayerControllerMP.class,
            "curBlockDamageMP", "field_78770_f");
    private final Field delayField = ReflectionHelper.findField(PlayerControllerMP.class,
            "blockHitDelay", "field_78781_i");
    private float lastProgress;

    public FastMine() {
        super("FastMine", Category.PLAYER, "Mines blocks faster.");
    }

    @Override
    public String info() {
        return speed.format();
    }

    @Override
    protected void onEnable() {
        lastProgress = 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.playerController == null) return;
        // Creative mode has no mining progress, so it is left as it is.
        if (mc.thePlayer.capabilities.isCreativeMode) return;
        try {
            int ticks = MiningMath.delayTicks(breakDelay.get());
            if (delayField.getInt(mc.playerController) > ticks) delayField.setInt(mc.playerController, ticks);

            float progress = progressField.getFloat(mc.playerController);
            // Only once per block, on the first tick that made progress.
            if (speed.get() > 1 && lastProgress == 0 && progress > 0) {
                progressField.setFloat(mc.playerController, MiningMath.boostedProgress(progress, speed.get()));
            }
            lastProgress = progress;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
