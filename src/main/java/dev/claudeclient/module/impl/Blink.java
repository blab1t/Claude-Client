package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Draw3D;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S06PacketUpdateHealth;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S13PacketDestroyEntities;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.network.play.server.S19PacketEntityHeadLook;
import net.minecraft.network.play.server.S1CPacketEntityMetadata;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S22PacketMultiBlockChange;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

/** Buffers selected network directions while preserving live entity movement and block updates when requested. */
public final class Blink extends Module {
    private static final String HANDLER_NAME = "claudeclient_blink";
    private static final int INBOUND = 0, OUTBOUND = 1, BOTH = 2;

    private final ModeSetting direction = add(new ModeSetting("Direction", "Inbound", "Inbound", "Outbound", "Both"),
            "Choose which packet direction Blink holds.");
    private final NumberSetting maxDuration = add(new NumberSetting("Max duration (seconds)", 5, 1, 30, 1),
            "Automatically disables Blink after this many seconds.");
    private final BooleanSetting showInitialPosition = add(new BooleanSetting("Show initial position", true),
            "Marks your position when Blink is enabled.");
    private final BooleanSetting realTimeRender = add(new BooleanSetting("Real Time Render", true),
            "Keeps remote player movement, equipment, and block updates visible while inbound packets are held.");
    private final BooleanSetting disableOnAttack = add(new BooleanSetting("Disable on attack", true),
            "Releases held packets when you attack an entity.");
    private final BooleanSetting disableOnBlockInteract = add(new BooleanSetting("Disable on block interact", true),
            "Releases held packets when you right-click a block.");
    private final BooleanSetting disableOnBlockDig = add(new BooleanSetting("Disable on block dig", true),
            "Releases held packets when you start mining a block.");

    private Channel channel;
    private BlinkHandler handler;
    private volatile boolean installScheduled;
    private int ticks;
    private volatile int activeDirection;
    private volatile boolean active;
    private volatile boolean liveRender;
    private AxisAlignedBB initialPosition;
    private List<AxisAlignedBB> remoteInitialPositions = Collections.emptyList();

    public Blink() {
        super("Blink", Category.OTHER, "Temporarily holds inbound and/or outbound network packets.");
    }

    @Override
    protected void onEnable() {
        active = true;
        liveRender = realTimeRender.get();
        ticks = 0;
        activeDirection = direction.is("Inbound") ? INBOUND : direction.is("Outbound") ? OUTBOUND : BOTH;
        initialPosition = mc.thePlayer == null ? null : mc.thePlayer.getEntityBoundingBox();
        remoteInitialPositions = snapshotRemotePlayers();
        channel = mc.getNetHandler() == null || mc.getNetHandler().getNetworkManager() == null
                ? null : mc.getNetHandler().getNetworkManager().channel();
        handler = channel == null ? null : new BlinkHandler(activeDirection);
        ensureInstalled();
    }

    @Override
    protected void onDisable() {
        deactivate();
    }

    private void deactivate() {
        active = false;
        final Channel oldChannel = channel;
        final BlinkHandler oldHandler = handler;
        channel = null;
        handler = null;
        installScheduled = false;
        initialPosition = null;
        remoteInitialPositions = Collections.emptyList();
        if (oldChannel == null || oldHandler == null) return;
        oldChannel.eventLoop().execute(() -> {
            ChannelPipeline pipeline = oldChannel.pipeline();
            if (pipeline.context(oldHandler) != null) pipeline.remove(oldHandler);
        });
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        liveRender = realTimeRender.get();
        if (mc.thePlayer == null || mc.theWorld == null || ++ticks >= maxDuration.get() * 20) {
            setEnabled(false);
            return;
        }
        ensureInstalled();
    }

    private void ensureInstalled() {
        final Channel currentChannel = channel;
        final BlinkHandler currentHandler = handler;
        if (!active || currentChannel == null || currentHandler == null || currentHandler.installed || installScheduled) return;
        installScheduled = true;
        currentChannel.eventLoop().execute(() -> {
            installScheduled = false;
            if (!active || channel != currentChannel || handler != currentHandler || !currentChannel.isOpen()) return;
            ChannelPipeline pipeline = currentChannel.pipeline();
            if (pipeline.context(currentHandler) != null) return;
            if (pipeline.get("packet_handler") != null) pipeline.addBefore("packet_handler", HANDLER_NAME, currentHandler);
        });
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (disableOnAttack.get() && event.entity == mc.thePlayer) disableNow();
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.entity != mc.thePlayer) return;
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && disableOnBlockInteract.get()
                || event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK && disableOnBlockDig.get()) {
            disableNow();
        }
    }

    private void disableNow() {
        setEnabled(false);
        deactivate();
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        if (!active || mc.theWorld == null) return;
        Draw3D.begin();
        if (showInitialPosition.get() && initialPosition != null) Draw3D.outline(initialPosition, 0xFF33FF66);
        if (realTimeRender.get() && activeDirection != OUTBOUND) {
            for (AxisAlignedBB anchor : remoteInitialPositions) Draw3D.outline(anchor, 0xFF4DEBFF);
        }
        Draw3D.end();
    }

    private List<AxisAlignedBB> snapshotRemotePlayers() {
        if (mc.theWorld == null || mc.thePlayer == null) return Collections.emptyList();
        List<AxisAlignedBB> positions = new ArrayList<>();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player != mc.thePlayer) positions.add(player.getEntityBoundingBox());
        }
        return Collections.unmodifiableList(positions);
    }

    private boolean passForLiveRender(Object packet) {
        if (!liveRender || activeDirection == OUTBOUND) return false;
        return packet instanceof S0CPacketSpawnPlayer
                || packet instanceof S13PacketDestroyEntities
                || packet instanceof S14PacketEntity
                || packet instanceof S18PacketEntityTeleport
                || packet instanceof S19PacketEntityHeadLook
                || packet instanceof S04PacketEntityEquipment
                || packet instanceof S1CPacketEntityMetadata
                || packet instanceof S21PacketChunkData
                || packet instanceof S22PacketMultiBlockChange
                || packet instanceof S23PacketBlockChange;
    }

    private static boolean passHitFeedback(Object packet) {
        if (packet instanceof S19PacketEntityStatus) return ((S19PacketEntityStatus) packet).getOpCode() == 2;
        return packet instanceof S06PacketUpdateHealth || packet instanceof S29PacketSoundEffect || packet instanceof S2APacketParticles;
    }

    private final class BlinkHandler extends ChannelDuplexHandler {
        private final Queue<Object> inbound = new ArrayDeque<>();
        private final Queue<PendingWrite> outbound = new ArrayDeque<>();
        private final int directionAtEnable;
        private volatile boolean installed;

        BlinkHandler(int directionAtEnable) {
            this.directionAtEnable = directionAtEnable;
        }

        @Override
        public void handlerAdded(ChannelHandlerContext context) {
            installed = true;
        }

        @Override
        public void channelRead(ChannelHandlerContext context, Object packet) {
            boolean hold = directionAtEnable == INBOUND || directionAtEnable == BOTH;
            if (!active || !hold || passHitFeedback(packet) || passForLiveRender(packet)) {
                context.fireChannelRead(packet);
                return;
            }
            inbound.add(packet);
        }

        @Override
        public void write(ChannelHandlerContext context, Object packet, ChannelPromise promise) {
            boolean hold = directionAtEnable == OUTBOUND || directionAtEnable == BOTH;
            if (!active || !hold) {
                context.write(packet, promise);
                return;
            }
            outbound.add(new PendingWrite(packet, promise));
        }

        @Override
        public void handlerRemoved(ChannelHandlerContext context) {
            installed = false;
            release(context);
        }

        @Override
        public void channelInactive(ChannelHandlerContext context) {
            release(context);
            context.fireChannelInactive();
        }

        private void release(ChannelHandlerContext context) {
            while (!inbound.isEmpty()) context.fireChannelRead(inbound.remove());
            while (!outbound.isEmpty()) {
                PendingWrite write = outbound.remove();
                context.write(write.packet, write.promise);
            }
            context.flush();
        }
    }

    private static final class PendingWrite {
        final Object packet;
        final ChannelPromise promise;

        PendingWrite(Object packet, ChannelPromise promise) {
            this.packet = packet;
            this.promise = promise;
        }
    }
}
