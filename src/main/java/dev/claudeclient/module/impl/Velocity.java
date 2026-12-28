package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Input;
import dev.claudeclient.util.Knockback;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Softens knockback with nothing but a jump and a hit, the way good players do. The motion itself is never touched:
 * a sprint jump adds 0.2 blocks per tick straight ahead, and a sprint hit on a player takes 40% of the own speed.
 *
 * <p>The game takes over a knockback right before a tick starts. Both have to happen in that same tick, because one
 * tick later the player is in the air and further away.
 */
public final class Velocity extends Module {
    /** Blocks that a jump has to save to be worth it. */
    private static final double WORTH_IT = 0.1;
    /** Blocks per tick upwards at the start of a jump. */
    private static final double JUMP = 0.42;
    /** Hits of a combo come 10 ticks apart or a bit more, since nobody can get hurt more often. */
    private static final int COMBO = 15;

    private static Velocity instance;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Smart", "Smart", "Jump reset", "Reduce", "Both"),
            "Jump reset jumps towards the attacker, Reduce hits back at once. Smart reduces, and jumps when it cannot hit a player.");
    private final NumberSetting jumpChance = add(new NumberSetting("Jump chance %", 60, 5, 100, 5),
            "How many hits get a jump reset. It needs you to sprint towards the attacker. Nobody times all of them.");
    private final NumberSetting perfectJumps = add(new NumberSetting("Perfect jumps %", 80, 5, 100, 5),
            "How many of the jump resets come in exactly the right tick. The others come late.");
    private final NumberSetting ticksOff = add(new NumberSetting("Ticks off", 2, 0, 5, 1),
            "How many ticks late the other jumps are at most, mostly fewer. You are in the air by then, so a late one rarely helps. 0 makes all of them perfect.");
    private final NumberSetting reduceChance = add(new NumberSetting("Reduce chance %", 80, 5, 100, 5),
            "How many hits get reduced. Only works while you attack a player, because hitting mobs does not slow you down.");
    private final NumberSetting reduceHits = add(new NumberSetting("Reduce hits", 1, 1, 3, 1),
            "For how many ticks in a row it hits back. Every one takes 40% of the speed that is left.");

    private final Random random = new Random();
    /** The motion after the last tick. Only the server changes it until the next one. */
    private double lastX, lastY, lastZ;
    /** Percent added to the chances. Wanders slowly, because everyone has good and bad moments. */
    private double form;
    private int sinceKnockback, hitsLeft;
    private boolean hitting;
    /** Ticks until the jump key goes down, or -1, and for how many more it stays down. */
    private int jumpIn = -1, jumpHeld;

    public Velocity() {
        super("Velocity", Category.COMBAT, "Takes less knockback by jumping or hitting back at the right moment.");
        instance = this;
    }

    /** Whether a hit in this very tick softens a knockback. Nothing should hold that click back. */
    static boolean needsHit() {
        return instance.hitting;
    }

    /** After the aim and the clicks of this tick are known, and before KB Displace holds one back. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onTickStart(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        hitting = false;
        sinceKnockback++;
        if (mc.currentScreen != null) {
            hitsLeft = 0;
            jumpIn = -1;
            return;
        }
        if (wasHit()) {
            soften(sinceKnockback < COMBO);
            sinceKnockback = 0;
        }
        if (jumpIn >= 0 && jumpIn-- == 0) {
            jumpHeld = 1 + random.nextInt(3);
            Input.hold(mc.gameSettings.keyBindJump, true);
        }
        if (hitsLeft == 0) return;
        hitsLeft--;
        hitting = canHit();
        if (hitting && !Input.isQueued(mc.gameSettings.keyBindAttack)) AutoClicker.hitNow();
    }

    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        lastX = mc.thePlayer.motionX;
        lastY = mc.thePlayer.motionY;
        lastZ = mc.thePlayer.motionZ;
        if (jumpHeld > 0 && --jumpHeld == 0) releaseJump();
    }

    private static void releaseJump() {
        KeyBinding jump = mc.gameSettings.keyBindJump;
        Input.hold(jump, mc.currentScreen == null && Input.isHeld(jump));
    }

    /** Whether the server has just thrown the player back. Damage alone sends the own motion again, or none. */
    private boolean wasHit() {
        EntityPlayerSP player = mc.thePlayer;
        if (player.motionX == lastX && player.motionY == lastY && player.motionZ == lastZ) return false;
        return player.hurtResistantTime > 0 && Knockback.isHit(Math.hypot(player.motionX, player.motionZ), player.motionY);
    }

    private void soften(boolean combo) {
        boolean hit = !mode.is("Jump reset") && canHit();
        boolean jump = !mode.is("Reduce") && Look.canJump() && jumpHelps();
        // Hitting back is at least as good against every single hit, and better in a combo: a jump often stays in the
        // air longer than the hit alone, and there the next hit throws much further.
        if (mode.is("Smart") && (hit || combo && mc.thePlayer.motionY < JUMP)) jump = false;
        form = form * 0.9 + random.nextGaussian() * 5;
        jumpIn = jump && succeeds(jumpChance) ? jumpDelay() : -1;
        hitsLeft = hit && succeeds(reduceChance) ? (int) Math.round(reduceHits.get()) : 0;
    }

    /** How many ticks late this jump is. Being off by one is more common than being off by a lot. */
    private int jumpDelay() {
        int most = (int) Math.round(ticksOff.get());
        if (most == 0 || succeeds(perfectJumps)) return 0;
        return 1 + random.nextInt(1 + random.nextInt(most));
    }

    private boolean succeeds(NumberSetting chance) {
        return random.nextDouble() * 100 < chance.get() + (chance.get() < 100 ? form : 0);
    }

    /** Only hits on players slow down, and only sprint hits or ones with the Knockback enchantment. */
    private static boolean canHit() {
        EntityPlayerSP player = mc.thePlayer;
        if (mc.objectMouseOver == null || !Players.isTarget(mc.objectMouseOver.entityHit, false) || player.isUsingItem()) return false;
        if (!player.isSprinting() && EnchantmentHelper.getKnockbackModifier(player) == 0) return false;
        // Hits out of nowhere would look strange.
        return Input.isHeld(mc.gameSettings.keyBindAttack) || player.ticksExisted - player.getLastAttackerTime() < 20;
    }

    /** Whether a jump in this tick shortens the way back. Without a sprint towards the attacker, it only makes it longer. */
    private static boolean jumpHelps() {
        // What happens anyway: the player may be jumping, and the autoclicker may have a click for this tick.
        boolean jumps = Look.jumpsNow(), hits = canHit() && Input.isQueued(mc.gameSettings.keyBindAttack);
        return thrownBack(hits, true) < thrownBack(hits, jumps) - WORTH_IT;
    }

    /** How many blocks this knockback throws the player back with a hit or a jump in this tick. */
    private static double thrownBack(boolean hit, boolean jump) {
        EntityPlayerSP player = mc.thePlayer;
        double speed = Math.hypot(player.motionX, player.motionZ), up = player.motionY;
        // Both as shares of the way back: 1 leads straight along with the knockback, -1 straight against it.
        double awayX = player.motionX / speed, awayZ = player.motionZ / speed, view = Math.toRadians(player.rotationYaw);
        double[] way = Look.walkingDirection();
        double walk = way[0] * awayX + way[1] * awayZ, ahead = Math.cos(view) * awayZ - Math.sin(view) * awayX;
        if (hit) speed *= 0.6;
        if (jump) {
            PotionEffect boost = player.getActivePotionEffect(Potion.jump);
            up = JUMP + (boost == null ? 0 : 0.1 * (boost.getAmplifier() + 1));
            // A hit ends the sprint. With the sprint key down it is back in time for the jump.
            if (player.isSprinting() && (!hit || mc.gameSettings.keyBindSprint.isKeyDown())) speed += 0.2 * ahead;
        }
        return Knockback.thrownBack(speed, up, walk * player.getAIMoveSpeed(), walk * player.jumpMovementFactor);
    }

    @Override
    protected void onDisable() {
        hitting = false;
        hitsLeft = 0;
        jumpIn = -1;
        if (jumpHeld > 0) releaseJump();
        jumpHeld = 0;
    }
}
