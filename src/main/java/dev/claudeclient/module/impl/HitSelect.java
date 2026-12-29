package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.SneakTiming;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/** Leaves out the clicks on an enemy that come at a bad moment. It never clicks by itself. */
public final class HitSelect extends Module {
    private static final String USEFUL = "Useful hits", SECOND = "Hit second", CRITICALS = "Criticals";
    /** Ticks without a hit from either side after which a new exchange starts. */
    private static final int EXCHANGE = 40;
    /** Ticks without anyone in front after which the waiting starts over. */
    private static final int LOST = 20;

    private final ModeSetting mode = add(new ModeSetting("Mode", SECOND, SECOND, USEFUL, CRITICALS),
            "Hit second lets the enemy start the exchange, so that you hit back. Useful hits only skips clicks while they still flash red and take no damage, which the others do too. Criticals also skips clicks while a jump takes you up.");
    private final NumberSetting chance = add(new NumberSetting("Chance %", 85, 5, 100, 5),
            "For how many of your hits it picks the moment. The others are left as you click them.");
    private final NumberSetting letThrough = add(new NumberSetting("Let through %", 15, 0, 100, 5),
            "How many of the bad clicks happen anyway. With 0 you never hit a flashing enemy, which looks like a machine.");
    private final NumberSetting wait = add(new NumberSetting("Wait for hit (ms)", 400, 0, 2000, 50),
            "How long you wait for the enemy to hit first. If they do not, you start. 50 ms are one tick.");
    private final NumberSetting variation = add(new NumberSetting("Wait variation %", 25, 0, 100, 5),
            "How much longer or shorter each wait is. With 0 it is always the same, which looks like a machine.");
    private final BooleanSetting mobs = add(new BooleanSetting("Also mobs", true),
            "Picks the moment for zombies and other mobs too, not only for players.");

    private final Random random = new Random();
    private final SneakTiming waits = new SneakTiming(random);
    private EntityLivingBase target;
    private int targetHurt, ownHurt;
    /** Whether the module picks the moment of the next hit. Decided once per hit, not with every click. */
    private boolean picks;
    /** Ticks left in the exchange, ticks waited for it to start, the most it waits, and ticks without a target. */
    private int exchange, waited, longest, lost;

    public HitSelect() {
        super("HitSelect", Category.COMBAT, "Skips clicks that would hit at a bad moment.");
        wait.showWhen(() -> mode.is(SECOND));
        variation.showWhen(() -> mode.is(SECOND));
    }

    /** After AutoClicker has clicked, and before KB Displace and others work with the click. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onTickStart(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        watch();
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (mc.currentScreen != null || !Input.isQueued(attack) || !skips()) return;
        while (attack.isPressed()) ;
    }

    /** A real click arrives in the middle of the tick, after the handler above. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onMouse(MouseEvent event) {
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        if (!event.buttonstate || event.button - 100 != attack.getKeyCode() || mc.currentScreen != null || !skips()) return;
        event.setCanceled(true);
        KeyBinding.setKeyBindState(attack.getKeyCode(), true);
    }

    private void watch() {
        EntityLivingBase ahead = KbDisplace.targetAhead(mobs.get());
        if (ahead == null) {
            if (++lost == LOST) waited = 0;
        } else {
            lost = 0;
            if (ahead != target) {
                target = ahead;
                targetHurt = ahead.hurtTime;
                roll();
            }
        }
        if (exchange > 0 && --exchange == 0) waited = 0;
        if (mc.thePlayer.hurtTime > ownHurt) exchange = EXCHANGE;
        ownHurt = mc.thePlayer.hurtTime;
        if (target != null) {
            if (target.hurtTime > targetHurt) {
                exchange = EXCHANGE;
                roll();
            }
            targetHurt = target.hurtTime;
        }
        if (ahead == null || exchange > 0) return;
        double spread = wait.get() * variation.get() / 100;
        if (waited++ == 0) longest = waits.next(wait.get() - spread, wait.get() + spread, 0, 0, 0);
    }

    private void roll() {
        picks = random.nextInt(100) < chance.get();
    }

    private boolean skips() {
        // Velocity needs its hit in exactly this tick.
        if (!picks || Velocity.needsHit()) return false;
        EntityLivingBase ahead = KbDisplace.targetAhead(mobs.get());
        return ahead != null && isBadMoment(ahead) && random.nextInt(100) >= letThrough.get();
    }

    private boolean isBadMoment(EntityLivingBase ahead) {
        // With a high ping, the flashing ends a bit earlier on the server.
        if (ahead.hurtTime > KbDisplace.pingTicks()) return true;
        if (mode.is(SECOND)) return exchange == 0 && waited <= longest;
        return mode.is(CRITICALS) && !mc.thePlayer.onGround && mc.thePlayer.motionY > 0
                && !mc.thePlayer.isInWater() && !mc.thePlayer.isOnLadder() && !mc.thePlayer.capabilities.isFlying;
    }

    @Override
    protected void onDisable() {
        target = null;
        picks = false;
        exchange = waited = lost = targetHurt = ownHurt = 0;
    }
}
