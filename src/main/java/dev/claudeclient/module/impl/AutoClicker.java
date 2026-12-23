package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.ClickPattern;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Players;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemSword;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Locale;
import java.util.Random;

public final class AutoClicker extends Module {
    private final ModeSetting technique = add(new ModeSetting("Technique", "Single", "Single", "Jitter", "Butterfly", "Drag"));
    private final NumberSetting cps = add(new NumberSetting("Average CPS", 9, 4, 20, 0.5));
    private final NumberSetting randomness = add(new NumberSetting("Randomness %", 100, 0, 200, 5));
    private final BooleanSetting changingHabits = add(new BooleanSetting("Changing habits", true));
    private final BooleanSetting exhaustion = add(new BooleanSetting("Exhaustion", true));
    private final NumberSetting stamina = add(new NumberSetting("Stamina (seconds)", 25, 5, 120, 5));
    private final BooleanSetting aimShake = add(new BooleanSetting("Jitter shakes aim", true));
    private final BooleanSetting slowDown = add(new BooleanSetting("Slower without enemy", false));
    private final NumberSetting slowDownBy = add(new NumberSetting("Slower by %", 25, 5, 60, 5));
    private final BooleanSetting missFlicks = add(new BooleanSetting("Miss on flicks", false));
    private final NumberSetting missChance = add(new NumberSetting("Miss chance %", 35, 5, 100, 5));
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapons only", true));
    private final BooleanSetting breakBlocks = add(new BooleanSetting("Mine blocks normally", true));

    private static final double ENEMY_RANGE = 6;
    /** Degrees per tick from which a turn counts as a flick. */
    private static final double FLICK = 15;

    private final Random random = new Random();
    private final ClickPattern pattern = new ClickPattern(random);
    private boolean clicking;
    private double nextClick, lastActive;
    private float lastYaw, lastPitch;

    public AutoClicker() {
        super("AutoClicker", Category.COMBAT, "Hold attack to click like a real hand would.");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        double now = System.nanoTime() / 1e6;
        if (mc.currentScreen != null || !Input.isHeld(attack) || weaponOnly.get() && !holdsWeapon()) {
            stop();
            return;
        }
        boolean onBlock = mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == MovingObjectType.BLOCK;
        if (breakBlocks.get() && onBlock) {
            stop();
            KeyBinding.setKeyBindState(attack.getKeyCode(), true);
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
        KeyBinding.setKeyBindState(attack.getKeyCode(), false);
        // After a lag spike, do not make up for the clicks that were missed.
        if (now - nextClick > 150) nextClick = now;
        while (nextClick <= now) {
            nextClick += nextDelay(tiresAfter);
            if (missFlicks.get() && isFlicking() && random.nextInt(100) < missChance.get()) continue;
            KeyBinding.setKeyBindState(attack.getKeyCode(), true);
            KeyBinding.onTick(attack.getKeyCode());
            if (technique.is("Jitter") && aimShake.get()) shakeAim();
        }
    }

    private double nextDelay(double tiresAfter) {
        ClickPattern.Style style = ClickPattern.Style.valueOf(technique.get().toUpperCase(Locale.ROOT));
        double speed = cps.get();
        if (slowDown.get() && !Players.isEnemyWithin(ENEMY_RANGE)) speed *= 1 - slowDownBy.get() / 100;
        double delay = pattern.next(style, speed, randomness.get() / 100, tiresAfter);
        // About twice a minute.
        if (changingHabits.get() && random.nextDouble() < delay / 30000) pattern.changeHabits();
        return delay;
    }

    private boolean isFlicking() {
        float yaw = MathHelper.wrapAngleTo180_float(mc.thePlayer.rotationYaw - lastYaw);
        return Math.abs(yaw) > FLICK || Math.abs(mc.thePlayer.rotationPitch - lastPitch) > FLICK;
    }

    /** Remembers the aim after every tick, to measure how far it moved by the next one. */
    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        lastYaw = mc.thePlayer.rotationYaw;
        lastPitch = mc.thePlayer.rotationPitch;
    }

    /** Whole mouse counts through the vanilla mouse path, so the turn is one a real mouse can make. */
    private void shakeAim() {
        float f = mc.gameSettings.mouseSensitivity * 0.6f + 0.2f;
        float count = f * f * f * 8;
        mc.thePlayer.setAngles(Math.round(random.nextGaussian() * 1.6) * count, Math.round(random.nextGaussian() * 1.1) * count);
    }

    private boolean holdsWeapon() {
        if (mc.thePlayer.getHeldItem() == null) return false;
        Item item = mc.thePlayer.getHeldItem().getItem();
        return item instanceof ItemSword || item instanceof ItemAxe;
    }

    private void stop() {
        if (!clicking) return;
        clicking = false;
        KeyBinding attack = mc.gameSettings.keyBindAttack;
        KeyBinding.setKeyBindState(attack.getKeyCode(), mc.currentScreen == null && Input.isHeld(attack));
    }

    @Override
    protected void onDisable() {
        stop();
    }
}
