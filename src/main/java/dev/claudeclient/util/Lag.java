package dev.claudeclient.util;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Holds back everything the server sends for a moment and then hands it on in the same order, like a short lag.
 *
 * <p>Anticheats ping right before and right after a knockback to see when it arrives. Answering the first ping long
 * before the second one would give it away, so everything always waits a few milliseconds here. That way the first
 * ping is still there when the knockback turns up.
 */
public abstract class Lag extends ChannelInboundHandlerAdapter {
    /** Milliseconds that everything waits. The game only looks at packets once per frame, so nobody notices. */
    private static final int AHEAD = 10;

    // Only the network thread uses these.
    private final Queue<Object> waiting = new ArrayDeque<>();
    private long arrived, passed;
    private Future<?> end;
    private ChannelHandlerContext context;

    private volatile boolean holding;

    /** How many milliseconds to hold everything back because of this packet, or 0. Runs on the network thread. */
    protected abstract int millis(Object packet);

    public final boolean isHolding() {
        return holding;
    }

    /** Ends the lag early. */
    public final void end() {
        if (holding) context.executor().execute(this::release);
    }

    @Override
    public void handlerAdded(ChannelHandlerContext context) {
        this.context = context;
    }

    @Override
    public void channelRead(ChannelHandlerContext context, Object packet) {
        waiting.add(packet);
        long number = ++arrived;
        if (holding) return;
        int millis = millis(packet);
        if (millis > 0) {
            holding = true;
            end = context.executor().schedule(this::release, millis, TimeUnit.MILLISECONDS);
        } else {
            context.executor().schedule(() -> {
                if (!holding) pass(number);
            }, AHEAD, TimeUnit.MILLISECONDS);
        }
    }

    private void release() {
        if (end != null) end.cancel(false);
        end = null;
        holding = false;
        pass(arrived);
    }

    private void pass(long upTo) {
        while (passed < upTo) {
            passed++;
            context.fireChannelRead(waiting.remove());
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext context) {
        release();
        context.fireChannelInactive();
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext context) {
        release();
    }
}
