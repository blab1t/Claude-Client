package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.util.Keys;
import dev.claudeclient.util.Look;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MouseHelper;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * Lets the mouse turn only the camera. The player gets the camera's rotation just while the world is drawn, because the
 * game also uses it to keep the camera out of walls and to choose which chunks to draw. The server never sees it.
 */
public final class Freelook extends Module {
    private static final String HOLD = "Hold", TOGGLE = "Toggle";

    private final ModeSetting mode = add(new ModeSetting("Mode", HOLD, HOLD, TOGGLE),
            "Hold looks around while the key is down. Toggle starts with one press and stops with the next.");

    private final BooleanSetting invertSideways = add(new BooleanSetting("Invert left/right", false),
            "Moving the mouse to the right turns the camera to the left, and the other way round.");
    private final BooleanSetting invertUpDown = add(new BooleanSetting("Invert up/down", false),
            "Moving the mouse up turns the camera down, and the other way round. Comes on top of Minecraft's own Invert Mouse.");

    private final CameraMouse cameraMouse = new CameraMouse();
    private boolean looking;
    /** Whether the key started this, so that letting go of it has to end it. */
    private boolean held;
    private float yaw, pitch;
    private int oldView;

    /** The player while they have the camera's rotation, or null. */
    private Entity turned;
    private float realYaw, realPrevYaw, realPitch, realPrevPitch;
    private boolean worldDrawn, inPlayer;

    public Freelook() {
        super("Freelook", Category.RENDER, "Look around yourself without turning. On while you hold its key, which is left Alt at first.");
    }

    @Override
    public int defaultKey() {
        return Keyboard.KEY_LMENU;
    }

    @Override
    public void keyPressed() {
        held = mode.is(HOLD);
        if (held) setEnabled(true);
        else toggle();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFrame(TickEvent.RenderTickEvent event) {
        turnBack();
        worldDrawn = inPlayer = false;
        if (event.phase != TickEvent.Phase.START) return;
        if (held && (mc.currentScreen != null || !Keys.isDown(getKey()))) {
            held = false;
            setEnabled(false);
        }
        boolean wanted = isEnabled() && mc.thePlayer != null && mc.getRenderViewEntity() == mc.thePlayer;
        if (wanted && !looking) start();
        if (!wanted) stop();
        if (!looking) return;
        mc.gameSettings.thirdPersonView = 1;
        cameraMouse.install();
    }

    private void start() {
        looking = true;
        yaw = mc.thePlayer.rotationYaw;
        pitch = mc.thePlayer.rotationPitch;
        oldView = mc.gameSettings.thirdPersonView;
    }

    private void stop() {
        if (!looking) return;
        looking = false;
        mc.gameSettings.thirdPersonView = oldView;
        cameraMouse.remove();
    }

    /** The last event before the game places the camera. It comes again for the hand, after the world. */
    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier event) {
        if (!worldDrawn && !inPlayer) turn();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onWorldDrawn(RenderWorldLastEvent event) {
        turnBack();
        worldDrawn = true;
    }

    /** The own body has to show where the player really looks. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void beforePlayer(RenderPlayerEvent.Pre event) {
        if (turned == null || event.entityPlayer != turned) return;
        turnBack();
        inPlayer = true;
    }

    @SubscribeEvent
    public void afterPlayer(RenderPlayerEvent.Post event) {
        if (!inPlayer || event.entityPlayer != mc.thePlayer) return;
        inPlayer = false;
        turn();
    }

    private void turn() {
        if (!looking || turned != null) return;
        turned = mc.thePlayer;
        realYaw = turned.rotationYaw;
        realPrevYaw = turned.prevRotationYaw;
        realPitch = turned.rotationPitch;
        realPrevPitch = turned.prevRotationPitch;
        turned.rotationYaw = turned.prevRotationYaw = yaw;
        turned.rotationPitch = turned.prevRotationPitch = pitch;
    }

    private void turnBack() {
        if (turned == null) return;
        turned.rotationYaw = realYaw;
        turned.prevRotationYaw = realPrevYaw;
        turned.rotationPitch = realPitch;
        turned.prevRotationPitch = realPrevPitch;
        turned = null;
    }

    @Override
    protected void onDisable() {
        turnBack();
        stop();
    }

    /** Takes the movement of the real mouse, which may be another mod's, and leaves none for the player. */
    private final class CameraMouse extends MouseHelper {
        private MouseHelper real;

        void install() {
            if (mc.mouseHelper == this) return;
            real = mc.mouseHelper;
            mc.mouseHelper = this;
        }

        void remove() {
            if (mc.mouseHelper == this) mc.mouseHelper = real;
        }

        @Override
        public void mouseXYChange() {
            real.mouseXYChange();
            double right = real.deltaX * Look.step();
            yaw += invertSideways.get() ? -right : right;
            double up = real.deltaY * Look.step();
            pitch = MathHelper.clamp_float((float) (pitch + (mc.gameSettings.invertMouse != invertUpDown.get() ? up : -up)), -90, 90);
        }

        @Override
        public void grabMouseCursor() {
            real.grabMouseCursor();
        }

        @Override
        public void ungrabMouseCursor() {
            real.ungrabMouseCursor();
        }
    }
}
