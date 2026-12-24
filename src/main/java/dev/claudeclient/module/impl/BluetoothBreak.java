package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.ModeSetting;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Accelerates the active block break, optionally limiting it to obsidian. */
public final class BluetoothBreak extends Module {
    private final ModeSetting mode = add(new ModeSetting("Mode", "All Blocks", "All Blocks", "Only Obsidian"),
            "Choose which blocks receive the accelerated break progress.");

    public BluetoothBreak() {
        super("Bluetooth Break", Category.OTHER, "Quickly finishes breaking the block under the crosshair.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null
                || mc.currentScreen != null || !mc.gameSettings.keyBindAttack.isKeyDown()) return;
        if (mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (mode.is("Only Obsidian")
                && mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock() != Blocks.obsidian) return;

        // Keep this just below completion so PlayerControllerMP sends the normal block-dig packet on its next update.
        float progress = ReflectionHelper.getPrivateValue(PlayerControllerMP.class, mc.playerController,
                "curBlockDamageMP", "field_78770_f");
        if (progress > 0.0f) {
            ReflectionHelper.setPrivateValue(PlayerControllerMP.class, mc.playerController,
                    Math.max(progress, 0.999f), "curBlockDamageMP", "field_78770_f");
        }
    }
}
