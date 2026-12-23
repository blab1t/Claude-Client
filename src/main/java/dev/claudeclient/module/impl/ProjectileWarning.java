package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Ballistics;
import dev.claudeclient.util.Draw3D;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ProjectileWarning extends Module {
    private final BooleanSetting paths = add(new BooleanSetting("Show flight paths", true));
    private final BooleanSetting text = add(new BooleanSetting("Show countdown", true));
    private final BooleanSetting sound = add(new BooleanSetting("Warning sound", true));
    private final BooleanSetting pearls = add(new BooleanSetting("Mark pearl landings", true));
    private final ColorSetting pearlColor = add(new ColorSetting("Pearl color", 0xA66BFF));
    private final NumberSetting volume = add(new NumberSetting("Volume %", 100, 10, 100, 5));
    private final NumberSetting margin = add(new NumberSetting("Near miss (blocks)", 0.4, 0, 2, 0.1));
    private final NumberSetting blast = add(new NumberSetting("Fireball blast (blocks)", 4, 0, 8, 0.5));
    private final ColorSetting color = add(new ColorSetting("Color", 0x3FD0E0));
    private final ColorSetting dangerColor = add(new ColorSetting("Danger color", 0xFF5C5C));

    private static final class Threat {
        final String name;
        final Ballistics.Path path;
        final boolean dangerous;

        Threat(String name, Ballistics.Path path, boolean dangerous) {
            this.name = name;
            this.path = path;
            this.dangerous = dangerous;
        }
    }

    private static final class Pearl {
        final Vec3 landing;
        /** Counts down while flying and stays below zero for a while after landing. */
        int ticksLeft;

        Pearl(Vec3 landing, int ticksLeft) {
            this.landing = landing;
            this.ticksLeft = ticksLeft;
        }
    }

    /** How long a mark stays after the pearl landed, in ticks. */
    private static final int KEEP_PEARL = 60;

    private final Map<Integer, Pearl> landings = new HashMap<>();
    private List<Threat> threats = new ArrayList<>();
    private int untilSound;

    public ProjectileWarning() {
        super("ProjectileWarning", Category.RENDER, "Shows where projectiles land and warns if one hits you.");
    }

    @Override
    protected void onDisable() {
        threats = new ArrayList<>();
        landings.clear();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || mc.thePlayer == null) return;
        List<Threat> found = new ArrayList<>();
        for (Pearl pearl : landings.values()) pearl.ticksLeft--;
        landings.values().removeIf(pearl -> pearl.ticksLeft < -KEEP_PEARL);
        for (Entity entity : mc.theWorld.loadedEntityList) {
            Ballistics.Shot shot = Ballistics.flying(entity);
            if (shot == null) continue;
            Ballistics.Path path = Ballistics.trace(mc.theWorld, shot, entity, margin.get());
            if (entity instanceof EntityEnderPearl) {
                if (path.lands) landings.put(entity.getEntityId(), new Pearl(path.end(), path.ticks));
                else landings.remove(entity.getEntityId());
            }
            found.add(new Threat(shot.name, path, isDangerous(entity, path)));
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

    private boolean isDangerous(Entity projectile, Ballistics.Path path) {
        // Something you just shot starts inside your own hitbox; it is only a threat if it flies towards you.
        Vec3 start = path.points.get(0), after = path.points.get(Math.min(1, path.points.size() - 1));
        Vec3 chest = mc.thePlayer.getPositionVector().addVector(0, 1, 0);
        boolean approaching = after.subtract(start).dotProduct(chest.subtract(start)) > 0 || projectile instanceof EntityFireball && path.points.size() == 2;
        if (projectile instanceof EntityArrow && ((EntityArrow) projectile).shootingEntity == mc.thePlayer) return false;
        if (path.hitEntity == mc.thePlayer) return approaching;
        return projectile instanceof EntityFireball && path.lands && path.end().distanceTo(chest) <= blast.get();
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
        if (pearls.get()) {
            for (Pearl pearl : landings.values()) {
                Vec3 at = pearl.landing;
                Trajectories.marker(at, pearlColor.get());
                String when = pearl.ticksLeft > 0 ? String.format(Locale.ROOT, "Pearl in %.1fs", pearl.ticksLeft / 20.0) : "Pearl landed";
                Draw3D.label(when, at.xCoord, at.yCoord + 0.5, at.zCoord, pearlColor.argb(0xFF));
            }
        }
        if (paths.get()) drawPaths();
        Draw3D.end();
    }

    private void drawPaths() {
        for (Threat threat : threats) {
            int rgb = (threat.dangerous ? dangerColor : color).get();
            Draw3D.line(threat.path.points, 0xD0000000 | rgb);
            // A marker on the player would cover the whole screen.
            if (threat.path.lands && threat.path.hitEntity != mc.thePlayer) Trajectories.marker(threat.path.end(), rgb);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        Threat next = nextHit();
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || !text.get() || next == null) return;
        String warning = String.format(Locale.ROOT, "%s in %.1fs", next.name, next.path.ticks / 20.0);
        int x = (event.resolution.getScaledWidth() - mc.fontRendererObj.getStringWidth(warning)) / 2;
        mc.fontRendererObj.drawStringWithShadow(warning, x, event.resolution.getScaledHeight() / 2f + 14, dangerColor.argb(0xFF));
    }
}
