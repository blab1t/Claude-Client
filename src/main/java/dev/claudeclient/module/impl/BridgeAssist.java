package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Only presses sneak. Aiming and placing stay with the player, so there are no fake rotations to detect. */
public final class BridgeAssist extends Module {
    private final NumberSetting maxEdge = add(new NumberSetting("Edge variation", 0.12, 0.02, 0.25, 0.01));
    private final NumberSetting minRelease = add(new NumberSetting("Min sneak release (ms)", 60, 0, 400, 5));
    private final NumberSetting maxRelease = add(new NumberSetting("Max sneak release (ms)", 140, 0, 400, 5));
    private final NumberSetting lingerChance = add(new NumberSetting("Sneak too long %", 5, 0, 40, 1));
    private final NumberSetting minPitch = add(new NumberSetting("Min look down angle", 60, 0, 90, 1));
    private final BooleanSetting backwardsOnly = add(new BooleanSetting("Only walking backwards", true));
    private final BooleanSetting blocksOnly = add(new BooleanSetting("Only holding blocks", true));

    private final Random random = new Random();
    private boolean sneaking;
    /** How far before the real edge to sneak. Rolled again for every block. */
    private double edge = 0.05;
    private double releaseAt;
    /** Slowly wandering rhythm: a bridge gets a bit slower or faster over time. */
    private double rhythm;

    public BridgeAssist() {
        super("BridgeAssist", Category.PLAYER, "Sneaks at block edges while you bridge.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if (mc.currentScreen != null || !isBridging()) {
            release();
            return;
        }
        double now = System.nanoTime() / 1e6;
        if (mc.thePlayer.onGround) {
            if (isAtEdge()) {
                sneaking = true;
                releaseAt = 0;
            } else if (sneaking && releaseAt == 0) {
                releaseAt = now + releaseDelay();
            }
        }
        if (sneaking && releaseAt != 0 && now >= releaseAt) {
            sneaking = false;
            edge = 0.02 + random.nextDouble() * (maxEdge.get() - 0.02);
        }
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        KeyBinding.setKeyBindState(sneak.getKeyCode(), sneaking || Input.isHeld(sneak));
    }

    private boolean isBridging() {
        if (mc.thePlayer.capabilities.isFlying || mc.thePlayer.rotationPitch < minPitch.get()) return false;
        if (backwardsOnly.get() && !Input.isHeld(mc.gameSettings.keyBindBack)) return false;
        return !blocksOnly.get() || mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() instanceof ItemBlock;
    }

    /** Whether nothing would be under the player's feet about a tick from now. */
    private boolean isAtEdge() {
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox();
        AxisAlignedBB feet = new AxisAlignedBB(box.minX + edge, box.minY - 0.5, box.minZ + edge, box.maxX - edge, box.minY - 0.01, box.maxZ - edge);
        // Motion was already slowed by friction; doubling it roughly covers the next step.
        AxisAlignedBB next = feet.offset(mc.thePlayer.motionX * 2, 0, mc.thePlayer.motionZ * 2);
        return mc.theWorld.getCollidingBoundingBoxes(mc.thePlayer, next).isEmpty();
    }

    /** Bell curve between min and max around the current rhythm, sometimes held clearly too long. */
    private double releaseDelay() {
        double low = Math.min(minRelease.get(), maxRelease.get()), high = Math.max(minRelease.get(), maxRelease.get());
        rhythm = rhythm * 0.9 + random.nextGaussian() * 0.08;
        double t = 0.5 + rhythm + random.nextGaussian() * 0.17;
        double delay = low + (high - low) * Math.max(0, Math.min(1, t));
        return random.nextInt(100) < lingerChance.get() ? delay + 80 + random.nextDouble() * 220 : delay;
    }

    private void release() {
        if (!sneaking) return;
        sneaking = false;
        releaseAt = 0;
        KeyBinding sneak = mc.gameSettings.keyBindSneak;
        KeyBinding.setKeyBindState(sneak.getKeyCode(), mc.currentScreen == null && Input.isHeld(sneak));
    }

    @Override
    protected void onDisable() {
        release();
    }
}
