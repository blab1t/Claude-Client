package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.ClickPattern;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Look;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Locale;
import java.util.Random;

/** Clicks like a hand would while the player holds a mouse button. */
public abstract class Clicker extends Module {
    private final ModeSetting technique;
    private final NumberSetting cps, randomness, stamina;
    private final BooleanSetting changingHabits, exhaustion, shake, silentShake;

    protected final Random random = new Random();
    private final ClickPattern pattern = new ClickPattern(random);
    private boolean clicking;
    private double nextClick, lastActive;
    /** Silent shaking in mouse counts. Settles again between clicks. */
    private double shakeYaw, shakePitch;

    protected Clicker(String name, Category category, String description, double averageCps, double maxCps) {
        super(name, category, description);
        technique = add(new ModeSetting("Technique", "Single", "Single", "Jitter", "Butterfly", "Drag"),
                "Single is one finger, Jitter a shaking arm, Butterfly two fingers in turn, Drag short fast bursts.");
        cps = add(new NumberSetting("Average CPS", averageCps, 4, maxCps, 0.5),
                "Clicks per second while rested. The real speed keeps moving around this.");
        randomness = add(new NumberSetting("Randomness %", 100, 0, 200, 5),
                "How uneven the clicks are. 0 is a machine, 100 is natural, more is sloppy.");
        changingHabits = add(new BooleanSetting("Changing habits", true),
                "Picks a slightly different pace and finger rhythm about twice a minute.");
        exhaustion = add(new BooleanSetting("Exhaustion", true),
                "Gets slower and less even the longer you click, and recovers while you pause.");
        stamina = add(new NumberSetting("Stamina (seconds)", 25, 5, 120, 5),
                "How long it takes until the hand is mostly tired.");
        shake = add(new BooleanSetting("Jitter shakes aim", true),
                "With the Jitter technique, every click moves the aim a little.");
        silentShake = add(new BooleanSetting("Silent shake", false),
                "Only the server sees the aim shake. Your own screen stays still.");
    }

    protected abstract KeyBinding button();

    /** Whether to click for the player right now. Otherwise the held button works as usual. */
    protected abstract boolean takesOver();

    /** Share of the set speed to click with. */
    protected double pace() {
        return 1;
    }

    /** Whether to leave out the click that is due now. */
    protected boolean misses() {
        return false;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        KeyBinding button = button();
        double now = System.nanoTime() / 1e6;
        if (mc.currentScreen != null || !Input.isHeld(button) || !takesOver()) {
            stop();
            return;
        }
        double tiresAfter = exhaustion.get() ? stamina.get() : 0;
        if (!clicking) {
            // The real press that started this was the first click.
            clicking = true;
            pattern.rest(now - lastActive, tiresAfter);
            nextClick = now + nextDelay(tiresAfter);
        }
        lastActive = now;
        KeyBinding.setKeyBindState(button.getKeyCode(), false);
        // After a lag spike, do not make up for the clicks that were missed.
        if (now - nextClick > 150) nextClick = now;
        while (nextClick <= now) {
            double pressed = nextClick, delay = nextDelay(tiresAfter);
            nextClick += delay;
            if (misses()) continue;
            // Fingers are up again before the next click. After a miss, vanilla ignores clicks until it sees that.
            KeyBinding.setKeyBindState(button.getKeyCode(), pressed + delay * (0.3 + 0.3 * random.nextDouble()) > now);
            KeyBinding.onTick(button.getKeyCode());
            if (technique.is("Jitter") && shake.get()) shakeAim();
        }
    }

    /** Clicks in this tick. While it clicks anyway, that is its next click, only earlier. */
    protected final void clickNow() {
        KeyBinding.onTick(button().getKeyCode());
        if (clicking) nextClick = System.nanoTime() / 1e6 + nextDelay(exhaustion.get() ? stamina.get() : 0);
    }

    private double nextDelay(double tiresAfter) {
        ClickPattern.Style style = ClickPattern.Style.valueOf(technique.get().toUpperCase(Locale.ROOT));
        double delay = pattern.next(style, cps.get() * pace(), randomness.get() / 100, tiresAfter);
        // About twice a minute.
        if (changingHabits.get() && random.nextDouble() < delay / 30000) pattern.changeHabits();
        return delay;
    }

    private void shakeAim() {
        double yaw = random.nextGaussian() * 1.6, pitch = random.nextGaussian() * 1.1;
        if (silentShake.get()) {
            shakeYaw += yaw;
            shakePitch += pitch;
        } else {
            Look.turn(Look.snap(yaw * Look.step()), Look.snap(pitch * Look.step()));
        }
    }

    /** After the clicks of this tick, so that the shaking never makes one miss. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player != mc.thePlayer) return;
        Look.turnSilently(Look.snap(shakeYaw * Look.step()), Look.snap(shakePitch * Look.step()));
        shakeYaw *= 0.55;
        shakePitch *= 0.55;
    }

    private void stop() {
        if (!clicking) return;
        clicking = false;
        KeyBinding.setKeyBindState(button().getKeyCode(), mc.currentScreen == null && Input.isHeld(button()));
    }

    @Override
    protected void onDisable() {
        stop();
        shakeYaw = shakePitch = 0;
    }
}
