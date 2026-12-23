package dev.claudeclient.module.impl;

import dev.claudeclient.gui.Render2D;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.BedScanner;
import dev.claudeclient.util.Players;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The first bed seen close to the player in a world counts as their own. Toggling the module picks again. */
public final class BedAlarm extends Module {
    private static final int SCAN_CHUNKS = 2;
    private static final double OWN_BED_RANGE = 25;

    private final NumberSetting distance = add(new NumberSetting("Distance", 15, 3, 40, 1),
            "How close an enemy has to get to your bed, in blocks.");
    private final BooleanSetting sound = add(new BooleanSetting("Sound", true),
            "Plays a sound every second while someone is there.");
    private final NumberSetting volume = add(new NumberSetting("Volume %", 100, 10, 100, 5),
            "How loud the sound is.");
    private final ColorSetting color = add(new ColorSetting("Color", 0xFF5C5C),
            "Color of the dot in the warning.");

    private final BedScanner scanner = new BedScanner();
    private World world;
    private BlockPos bed;
    private String warning;
    private int untilSound, goneTicks;

    public BedAlarm() {
        super("BedAlarm", Category.RENDER, "Warns when an enemy gets close to your bed.");
    }

    @Override
    protected void onDisable() {
        scanner.clear();
        bed = null;
        warning = null;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || mc.thePlayer == null) return;
        if (world != mc.theWorld) {
            world = mc.theWorld;
            bed = null;
        }
        warning = null;
        if (bed == null) {
            scanner.update(SCAN_CHUNKS);
            bed = closestBed();
            goneTicks = 0;
            return;
        }
        // While the bed is out of loaded range there is nothing to check.
        if (!mc.theWorld.isBlockLoaded(bed, false)) return;
        if (!BedScanner.isHead(mc.theWorld.getBlockState(bed))) {
            if (goneTicks++ < 100) warning = "Your bed is gone";
            return;
        }
        warnAboutEnemies();
    }

    private void warnAboutEnemies() {
        EntityPlayer closest = null;
        double nearest = distance.get();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            double blocks = Math.sqrt(player.getDistanceSqToCenter(bed));
            if (blocks > nearest || !Players.isEnemy(player)) continue;
            nearest = blocks;
            closest = player;
        }
        untilSound--;
        if (closest == null) {
            untilSound = 0;
            return;
        }
        warning = closest.getName() + (closest.isInvisible() ? " (invisible)" : "") + " is " + Math.round(nearest) + "m from your bed";
        if (sound.get() && untilSound <= 0) {
            mc.thePlayer.playSound("note.bass", volume.get().floatValue() / 100, 1.2f);
            untilSound = 20;
        }
    }

    private BlockPos closestBed() {
        BlockPos closest = null;
        double nearest = OWN_BED_RANGE * OWN_BED_RANGE;
        for (BlockPos head : scanner.beds()) {
            double blocks = mc.thePlayer.getDistanceSqToCenter(head);
            if (blocks > nearest) continue;
            nearest = blocks;
            closest = head;
        }
        return closest;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || warning == null) return;
        Render2D ui = Render2D.OVERLAY;
        ui.begin();
        ui.pill(warning, ui.screenWidth() / 2, ui.screenHeight() / 4, 0.5f, color.argb(0xFF));
        ui.end();
    }
}
