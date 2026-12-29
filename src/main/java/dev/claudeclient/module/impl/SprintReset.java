package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Players;
import dev.claudeclient.util.SneakTiming;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Only the first hit of a sprint has extra knockback. On the server that hit ends the sprint, but the client is not
 * told and never starts a new one. So the sprint has to end here too, for at least one tick.
 */
public final class SprintReset extends Module {
    private static final String W_TAP = "W Tap", S_TAP = "S Tap", SNEAK = "Sneak", NO_STOP = "No Stop";
    /** Ticks after a hit in which the target takes no other one. */
    private static final int INVULNERABLE = 9;

    private static SprintReset instance;

    private final ModeSetting mode = add(new ModeSetting("Mode", W_TAP, W_TAP, S_TAP, SNEAK, NO_STOP),
            "W Tap lets go of W, S Tap also steps back, Sneak taps sneak. No Stop keeps walking and only leaves out the sprint for one tick.");
    private final NumberSetting chance = add(new NumberSetting("Chance %", 90, 5, 100, 5),
            "After how many of your hits it resets the sprint.");
    private final NumberSetting minDelay = add(new NumberSetting("Min delay (ms)", 0, 0, 300, 5),
            "The shortest wait between the hit and the tap.");
    private final NumberSetting maxDelay = add(new NumberSetting("Max delay (ms)", 80, 0, 300, 5),
            "The longest wait between the hit and the tap.");
    private final NumberSetting minHold = add(new NumberSetting("Min hold (ms)", 50, 50, 300, 5),
            "The shortest tap. Short ones keep you faster.");
    private final NumberSetting maxHold = add(new NumberSetting("Max hold (ms)", 130, 50, 300, 5),
            "The longest normal tap. Long ones keep you further away.");
    private final NumberSetting slowChance = add(new NumberSetting("Slow tap %", 8, 0, 50, 1),
            "How often a tap takes up to 100 ms longer, like it happens to people.");
    private final BooleanSetting mobs = add(new BooleanSetting("Also mobs", true),
            "Taps after hits on zombies and other mobs too, not only on players.");

    private final Random random = new Random();
    private final SneakTiming delays = new SneakTiming(random), holds = new SneakTiming(random);
    /** Ticks until the tap starts, until it ends, and until the next hit counts. */
    private int wait, left, pause;
    /** The mode of the tap that is going on, since the setting may change in the middle. */
    private String tapping = W_TAP;

    public SprintReset() {
        super("Sprint Reset", Category.COMBAT, "Starts a new sprint after each hit, so that every hit has full knockback.");
        instance = this;
        minHold.showWhen(() -> !mode.is(NO_STOP));
        maxHold.showWhen(() -> !mode.is(NO_STOP));
        slowChance.showWhen(() -> !mode.is(NO_STOP));
    }

    static boolean isOn() {
        return instance.isActive();
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (event.entityPlayer != mc.thePlayer || pause > 0 || wait > 0 || left > 0) return;
        if (!mc.thePlayer.isSprinting() || !Players.isTarget(event.target, mobs.get())) return;
        // Hits only count after the flashing. With a high ping it ends a bit earlier on the server.
        if (((EntityLivingBase) event.target).hurtTime > KbDisplace.pingTicks()) return;
        pause = INVULNERABLE;
        if (random.nextInt(100) < chance.get()) wait = 1 + delays.next(minDelay.get(), maxDelay.get(), 0, 0, 0);
    }

    /** After Sprint, which presses its key in every tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        if (pause > 0) pause--;
        boolean walking = mc.currentScreen == null && Input.isHeld(mc.gameSettings.keyBindForward);
        if (left > 0 && (--left == 0 || !walking)) {
            left = 0;
            release();
            // Same as pressing the sprint key together with W.
            if (walking && !mc.thePlayer.isUsingItem()) mc.thePlayer.setSprinting(true);
        } else if (wait > 0 && --wait == 0 && walking) {
            tapping = mode.get();
            left = tapping.equals(NO_STOP) ? 1 : Math.max(1, holds.next(minHold.get(), maxHold.get(), slowChance.get(), 20, 100));
        }
        if (left > 0) press();
    }

    private void press() {
        GameSettings keys = mc.gameSettings;
        if (tapping.equals(SNEAK)) {
            Input.hold(keys.keyBindSneak, true);
        } else if (tapping.equals(NO_STOP)) {
            Input.hold(keys.keyBindSprint, false);
            mc.thePlayer.setSprinting(false);
        } else {
            Input.hold(keys.keyBindForward, false);
            if (tapping.equals(S_TAP)) Input.hold(keys.keyBindBack, true);
        }
    }

    private void release() {
        GameSettings keys = mc.gameSettings;
        if (tapping.equals(SNEAK)) {
            giveBack(keys.keyBindSneak);
        } else if (tapping.equals(NO_STOP)) {
            giveBack(keys.keyBindSprint);
        } else {
            giveBack(keys.keyBindForward);
            if (tapping.equals(S_TAP)) giveBack(keys.keyBindBack);
        }
    }

    private static void giveBack(KeyBinding key) {
        Input.hold(key, mc.currentScreen == null && Input.isHeld(key));
    }

    @Override
    protected void onDisable() {
        if (left > 0) release();
        wait = left = pause = 0;
    }
}
