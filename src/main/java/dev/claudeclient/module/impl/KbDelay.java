package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Knockback;
import dev.claudeclient.util.Lag;
import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Holds knockback back until it does less. Holding back the knockback alone would be easy to notice, because everything
 * the server sent after it gets answered in time. So everything waits, which is what a short lag looks like.
 *
 * <p>Waiting alone changes nothing: when every hit of a fight comes later by the same time, all of them throw as far as
 * before. What helps is the ground, and the next hit: a knockback replaces the motion, so of two that arrive together
 * only the last one counts.
 */
public final class KbDelay extends Module {
    private final ModeSetting until = add(new ModeSetting("Until", "Next hit", "Next hit", "Landing", "Time is up"),
            "Next hit: two hits throw you only once. Landing: hits in the air wait for the ground. Time is up: just later, not less.");
    private final NumberSetting longest = add(new NumberSetting("Longest wait (ms)", 600, 20, 800, 10),
            "Then the knockback comes anyway. In a fight, hits are 500 ms apart or a bit more, so Next hit needs about 600.");
    private final NumberSetting variation = add(new NumberSetting("Variation %", 15, 0, 60, 5),
            "How much shorter the longest wait can get, so that it is not always the same.");
    private final NumberSetting chance = add(new NumberSetting("Chance %", 60, 5, 100, 5),
            "How many hits get delayed. Everything else from the server waits too, so to it this looks like lag.");

    private final Random random = new Random();
    private Channel connection;
    private Lag lag;
    /** Whether what waits now goes on as soon as the player stands on the ground. */
    private volatile boolean untilGround;

    public KbDelay() {
        super("KB Delay", Category.COMBAT, "Holds knockback back until it throws you less.");
    }

    @Override
    protected void onEnable() {
        lag = new Lag() {
            @Override
            protected int millis(Object packet) {
                return delayFor(packet);
            }
        };
        connection = mc.getNetHandler().getNetworkManager().channel();
        change(connection, lag, true);
    }

    @Override
    protected void onDisable() {
        change(connection, lag, false);
    }

    /** On the network thread, so that the connection cannot close in the middle of it. */
    private static void change(Channel connection, Lag lag, boolean add) {
        connection.eventLoop().execute(() -> {
            ChannelPipeline handlers = connection.pipeline();
            if (add && handlers.get("packet_handler") != null) handlers.addBefore("packet_handler", "claudeclient_lag", lag);
            if (!add && handlers.context(lag) != null) handlers.remove(lag);
        });
    }

    /** Runs on the network thread. */
    private int delayFor(Object packet) {
        EntityPlayer player = mc.thePlayer;
        if (!(packet instanceof S12PacketEntityVelocity) || player == null) return 0;
        S12PacketEntityVelocity hit = (S12PacketEntityVelocity) packet;
        if (hit.getEntityID() != player.getEntityId()) return 0;
        if (!Knockback.isHit(Math.hypot(hit.getMotionX(), hit.getMotionZ()) / 8000, hit.getMotionY() / 8000.0)) return 0;
        if (lag.isHolding()) {
            // This is the next hit, and the one that waits is as good as gone.
            if (until.is("Next hit")) untilGround = true;
            return 0;
        }
        if (until.is("Landing") && player.onGround || random.nextDouble() * 100 >= chance.get()) return 0;
        untilGround = until.is("Landing");
        double shorter = Math.min(1, Math.abs(random.nextGaussian()) * 0.5) * variation.get() / 100;
        return (int) Math.round(longest.get() * (1 - shorter));
    }

    /** The next tick starts with the knockback then, while the player still stands on the ground. */
    @SubscribeEvent
    public void onTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || !lag.isHolding() || !untilGround) return;
        // Not always in the very first tick on the ground.
        if (mc.thePlayer.onGround && random.nextInt(3) > 0) lag.end();
    }
}
