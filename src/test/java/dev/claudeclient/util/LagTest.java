package dev.claudeclient.util;

import io.netty.bootstrap.Bootstrap;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.local.LocalAddress;
import io.netty.channel.local.LocalChannel;
import io.netty.channel.local.LocalEventLoopGroup;
import io.netty.channel.local.LocalServerChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Sends words through a real connection. "hit" is the knockback. */
public class LagTest {
    private static final int HOLD = 200;

    private final EventLoopGroup threads = new LocalEventLoopGroup(1);
    private final List<String> got = Collections.synchronizedList(new ArrayList<>());
    private final List<Long> times = Collections.synchronizedList(new ArrayList<>());
    private final Lag lag = new Lag() {
        @Override
        protected int millis(Object packet) {
            return packet.equals("hit") ? HOLD : 0;
        }
    };
    private Channel server, client;

    @Before
    public void connect() throws Exception {
        LocalAddress address = new LocalAddress("lag" + System.nanoTime());
        CountDownLatch connected = new CountDownLatch(1);
        new ServerBootstrap().group(threads).channel(LocalServerChannel.class).childHandler(new ChannelInboundHandlerAdapter() {
            @Override
            public void channelActive(ChannelHandlerContext context) {
                server = context.channel();
                connected.countDown();
            }
        }).bind(address).sync();
        client = new Bootstrap().group(threads).channel(LocalChannel.class).handler(new ChannelInboundHandlerAdapter()).connect(address).sync().channel();
        connected.await();
        client.pipeline().addLast("packet_handler", new ChannelInboundHandlerAdapter() {
            @Override
            public void channelRead(ChannelHandlerContext context, Object packet) {
                times.add(System.nanoTime() / 1_000_000);
                got.add((String) packet);
            }

            @Override
            public void channelInactive(ChannelHandlerContext context) {
                got.add("closed");
            }
        });
        client.pipeline().addBefore("packet_handler", "lag", lag);
    }

    @After
    public void disconnect() {
        threads.shutdownGracefully(0, 1, java.util.concurrent.TimeUnit.SECONDS);
    }

    private void send(String... words) throws Exception {
        for (String word : words) server.writeAndFlush(word).sync();
    }

    @Test
    public void thePingBeforeTheKnockbackWaitsWithIt() throws Exception {
        send("walk");
        Thread.sleep(60);
        assertEquals("nothing to hold back", Arrays.asList("walk"), got);
        send("ping 1", "hit", "ping 2");
        Thread.sleep(HOLD / 2);
        send("walk");
        assertTrue(lag.isHolding());
        assertEquals(Arrays.asList("walk"), got);
        Thread.sleep(HOLD);
        assertFalse(lag.isHolding());
        assertEquals(Arrays.asList("walk", "ping 1", "hit", "ping 2", "walk"), got);
        assertTrue("all of it at once", times.get(4) - times.get(1) < 15);
    }

    @Test
    public void anEarlyEndDoesNotCutTheNextOneShort() throws Exception {
        send("hit");
        Thread.sleep(HOLD / 2);
        lag.end();
        Thread.sleep(30);
        assertEquals(Arrays.asList("hit"), got);
        send("hit");
        // The first one would have ended by now.
        Thread.sleep(HOLD * 3 / 4);
        assertTrue(lag.isHolding());
        assertEquals(1, got.size());
        Thread.sleep(HOLD / 2);
        assertEquals(2, got.size());
    }

    @Test
    public void nothingGetsLost() throws Exception {
        send("hit", "a", "b");
        Thread.sleep(20);
        client.pipeline().remove(lag);
        send("c");
        Thread.sleep(20);
        assertEquals("switched off", Arrays.asList("hit", "a", "b", "c"), got);
    }

    @Test
    public void aClosedConnectionStillGetsTheRest() throws Exception {
        send("hit", "you were kicked");
        server.close().sync();
        Thread.sleep(50);
        assertEquals(Arrays.asList("hit", "you were kicked", "closed"), got);
    }
}
