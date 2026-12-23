package dev.claudeclient.module.impl;

import dev.claudeclient.gui.Render2D;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Ballistics;
import dev.claudeclient.util.Draw3D;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProjectileWarning extends Module {
    private final BooleanSetting paths = add(new BooleanSetting("Show flight paths", true),
            "Draws where everything in the air is going.");
    private final BooleanSetting text = add(new BooleanSetting("Show countdown", true),
            "Writes what is about to hit you, and when.");
    private final BooleanSetting sound = add(new BooleanSetting("Warning sound", true),
            "Beeps before something hits you, faster the closer it gets.");
    private final NumberSetting volume = add(new NumberSetting("Volume %", 100, 10, 100, 5),
            "How loud the beeps are.");
    private final BooleanSetting pearls = add(new BooleanSetting("Mark pearl landings", true),
            "Shows where a flying pearl lands, and when.");
    private final NumberSetting margin = add(new NumberSetting("Near miss (blocks)", 0.4, 0, 2, 0.1),
            "Also warns about shots that miss you by this much.");
    private final NumberSetting blast = add(new NumberSetting("Fireball blast (blocks)", 4, 0, 8, 0.5),
            "Also warns about fireballs that explode this close to you.");
    private final ColorSetting dangerColor = add(new ColorSetting("Danger color", 0xFF5C5C),
            "For everything that is going to hit you.");
    private final LandingColors colors = new LandingColors(this::add);

    private static final class Threat {
        final String name;
        final Ballistics.Path path;
        final boolean pearl, dangerous;

        Threat(String name, Ballistics.Path path, boolean pearl, boolean dangerous) {
            this.name = name;
            this.path = path;
            this.pearl = pearl;
            this.dangerous = dangerous;
        }

        String countdown() {
            return String.format(Locale.ROOT, "%s in %.1fs", name, path.ticks / 20.0);
        }
    }

    private List<Threat> threats = new ArrayList<>();
    private int untilSound;

    public ProjectileWarning() {
        super("ProjectileWarning", Category.RENDER, "Shows where projectiles land and warns if one hits you.");
        // In singleplayer the player can be the very first entity. Its id 0 also means "nobody shot this" to vanilla,
        // which then leaves out the speed of their arrows on this side: they drop to the ground instead of flying.
        ReflectionHelper.setPrivateValue(Entity.class, null, 1, "nextEntityID", "field_70152_a");
    }

    @Override
    protected void onDisable() {
        threats = new ArrayList<>();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || mc.thePlayer == null) return;
        List<Threat> found = new ArrayList<>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            Ballistics.Shot shot = Ballistics.flying(entity);
            if (shot == null) continue;
            Ballistics.Path path = Ballistics.trace(mc.theWorld, shot, margin.get());
            found.add(new Threat(shot.name, path, entity instanceof EntityEnderPearl, isDangerous(entity, path)));
        }
        threats = found;

        Threat next = nextHit();
        untilSound--;
        if (next == null) untilSound = 0;
        else if (sound.get() && untilSound <= 0) {
            mc.thePlayer.playSound("note.pling", volume.get().floatValue() / 100, 1.6f);
            // Beeps faster the closer it gets.
            untilSound = Math.max(2, Math.min(10, next.path.ticks / 3));
        }
    }

    /** Own projectiles count too: an arrow shot straight up comes back. */
    private boolean isDangerous(Entity projectile, Ballistics.Path path) {
        // Pearls do no damage, and pass through whoever threw them.
        if (projectile instanceof EntityEnderPearl) return false;
        if (path.hitEntity == mc.thePlayer) return true;
        Vec3 chest = mc.thePlayer.getPositionVector().addVector(0, 1, 0);
        return projectile instanceof EntityFireball && (path.side != null || path.hitEntity != null) && path.end().distanceTo(chest) <= blast.get();
    }

    private Threat nextHit() {
        Threat next = null;
        for (Threat threat : threats) {
            if (threat.dangerous && (next == null || threat.path.ticks < next.path.ticks)) next = threat;
        }
        return next;
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw3D.begin();
        for (Threat threat : threats) {
            boolean marked = threat.pearl && pearls.get();
            if (!paths.get() && !marked) continue;
            int rgb = threat.dangerous ? dangerColor.get() : colors.of(threat.path);
            LandingColors.draw(threat.path, rgb, event.partialTicks);
            Vec3 at = threat.path.end();
            if (marked && threat.path.side != null) Draw3D.label(threat.countdown(), at.xCoord, at.yCoord + 0.5, at.zCoord, 0xFF000000 | rgb);
        }
        Draw3D.end();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        Threat next = nextHit();
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || !text.get() || next == null) return;
        Render2D ui = Render2D.OVERLAY;
        ui.begin();
        ui.pill(next.countdown(), ui.screenWidth() / 2, ui.screenHeight() / 2 + 36, 0.5f, dangerColor.argb(0xFF));
        ui.end();
    }
}
