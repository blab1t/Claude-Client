package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class AutoClicker extends Clicker {
    private static final double ENEMY_RANGE = 6;
    /** Degrees per tick from which a turn counts as a flick. */
    private static final double FLICK = 15;

    private final BooleanSetting slowDown = add(new BooleanSetting("Slower without enemy", false),
            "Clicks slower while no enemy is within 6 blocks.");
    private final NumberSetting slowDownBy = add(new NumberSetting("Slower by %", 25, 5, 60, 5),
            "How much slower it clicks without an enemy.");
    private final BooleanSetting missFlicks = add(new BooleanSetting("Miss on flicks", false),
            "Sometimes leaves out a click while you turn fast.");
    private final NumberSetting missChance = add(new NumberSetting("Miss chance %", 35, 5, 100, 5),
            "How many clicks are left out during a fast turn.");
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapons only", true),
            "Only clicks while you hold a sword, an axe or a stick.");
    private final BooleanSetting breakBlocks = add(new BooleanSetting("Mine blocks normally", true),
            "Keeps the button down on blocks, so you can still break them. In the middle of a fight only on beds.");

    private static AutoClicker instance;

    private float lastYaw, lastPitch;
    /** The entity id of the last one hit, and when, in milliseconds. */
    private int fought;
    private double lastHit = Double.NEGATIVE_INFINITY;

    public AutoClicker() {
        super("AutoClicker", Category.COMBAT, "Hold attack to click like a real hand would.", 9, 20);
        instance = this;
    }

    /** Hits in this tick, for other modules. The speed of the clicks stays the same. */
    static void hitNow() {
        instance.clickNow();
    }

    @Override
    protected KeyBinding button() {
        return mc.gameSettings.keyBindAttack;
    }

    @Override
    protected boolean takesOver() {
        if (weaponOnly.get() && !Players.holdsWeapon()) return false;
        return !breakBlocks.get() || mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit != MovingObjectType.BLOCK || isFighting();
    }

    /** In the middle of a fight, a crosshair on the ground does not mean digging. Only a bed is worth it then. */
    private boolean isFighting() {
        if (System.nanoTime() / 1e6 - lastHit > 1500) return false;
        Entity enemy = mc.theWorld.getEntityByID(fought);
        return Players.isTarget(enemy, true) && mc.thePlayer.getDistanceToEntity(enemy) < ENEMY_RANGE
                && mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock() != Blocks.bed;
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (event.entityPlayer != mc.thePlayer || !Players.isTarget(event.target, true)) return;
        fought = event.target.getEntityId();
        lastHit = System.nanoTime() / 1e6;
    }

    @Override
    protected double pace() {
        return slowDown.get() && !Players.isEnemyWithin(ENEMY_RANGE) ? 1 - slowDownBy.get() / 100 : 1;
    }

    @Override
    protected boolean misses() {
        if (!missFlicks.get() || random.nextInt(100) >= missChance.get()) return false;
        float yaw = MathHelper.wrapAngleTo180_float(Look.realYaw() - lastYaw);
        return Math.abs(yaw) > FLICK || Math.abs(Look.realPitch() - lastPitch) > FLICK;
    }

    /** Remembers the aim after every tick, to measure how far it moved by the next one. */
    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        lastYaw = mc.thePlayer.rotationYaw;
        lastPitch = mc.thePlayer.rotationPitch;
    }
}
