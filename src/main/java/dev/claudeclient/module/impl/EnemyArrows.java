package dev.claudeclient.module.impl;

import dev.claudeclient.gui.Render2D;
import dev.claudeclient.gui.Theme;
import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.ModeSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Look;
import dev.claudeclient.util.Players;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class EnemyArrows extends Module {
    private static final int NEAR = 0xFF5C5C, MIDDLE = 0xFFC145, FAR = 0x4CC38A;
    /** Outlines as x, y pairs, pointing up. The first point has to see all others. */
    private static final float[] ARROW = {0, -9, 7.5f, 7.5f, 0, 4, -7.5f, 7.5f};
    private static final float[] TRIANGLE = {0, -8, 8, 6, -8, 6};
    private static final float[] CHEVRON = {0, -7, 9, 3.5f, 6, 6.5f, 0, 0, -6, 6.5f, -9, 3.5f};
    private static final float[] DOT = new float[48];

    static {
        for (int i = 0; i < DOT.length / 2; i++) {
            DOT[i * 2] = 5 * (float) Math.sin(i * 4 * Math.PI / DOT.length);
            DOT[i * 2 + 1] = -5 * (float) Math.cos(i * 4 * Math.PI / DOT.length);
        }
    }

    private final ModeSetting shape = add(new ModeSetting("Shape", "Arrow", "Arrow", "Triangle", "Chevron", "Dot"),
            "What points to an enemy.");
    private final NumberSetting size = add(new NumberSetting("Arrow size %", 100, 50, 300, 10),
            "How big each arrow is.");
    private final NumberSetting radius = add(new NumberSetting("Circle radius", 70, 20, 250, 5),
            "How far from your crosshair the arrows are.");
    private final NumberSetting opacity = add(new NumberSetting("Opacity %", 90, 10, 100, 5),
            "Lower is more see-through.");
    private final BooleanSetting outline = add(new BooleanSetting("Outline", true),
            "A dark edge, so the arrows stand out on bright ground.");
    private final ModeSetting colorBy = add(new ModeSetting("Color by", "Team", "Team", "Distance", "Fixed"),
            "Team color, red when close to green when far, or always the color below.");
    private final ColorSetting color = add(new ColorSetting("Color", 0xFF7A45),
            "For Fixed, and for players without a team color.");
    private final BooleanSetting fade = add(new BooleanSetting("Fade when far", false),
            "Makes the arrows of far away enemies more see-through.");
    private final BooleanSetting distance = add(new BooleanSetting("Show distance", true),
            "Writes how many blocks away the enemy is.");
    private final BooleanSetting names = add(new BooleanSetting("Show name", false),
            "Writes who it is.");
    private final BooleanSetting inView = add(new BooleanSetting("Also in view", false),
            "Also points to enemies you can already see.");
    private final NumberSetting range = add(new NumberSetting("Range", 40, 5, 100, 5),
            "Ignores enemies further away than this many blocks.");

    public EnemyArrows() {
        super("EnemyArrows", Category.RENDER, "Points to enemies outside your view.");
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        Render2D ui = Render2D.OVERLAY;
        ui.begin();
        double halfView = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(mc.gameSettings.fovSetting / 2)) * mc.displayWidth / mc.displayHeight));
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            float blocks = mc.thePlayer.getDistanceToEntity(player);
            if (blocks > range.get() || !Players.isEnemy(player)) continue;
            double yaw = Look.angles(mc.thePlayer.getPositionVector(), player.getPositionVector())[0];
            double angle = MathHelper.wrapAngleTo180_double(yaw - mc.thePlayer.rotationYaw);
            if (inView.get() || Math.abs(angle) >= halfView) draw(ui, player, blocks, (float) angle);
        }
        ui.end();
    }

    private void draw(Render2D ui, EntityPlayer player, float blocks, float angle) {
        float far = blocks / range.get().floatValue();
        float strength = opacity.get().floatValue() / 100 * (fade.get() ? 1 - 0.75f * far : 1);
        int argb = Theme.fade(0xFF000000 | colorOf(player, far), strength);
        float x = ui.screenWidth() / 2 + (float) Math.sin(Math.toRadians(angle)) * radius.get().floatValue();
        float y = ui.screenHeight() / 2 - (float) Math.cos(Math.toRadians(angle)) * radius.get().floatValue();
        float scale = size.get().floatValue() / 100;
        ui.polygon(points(), x, y, scale, angle, argb, outline.get() ? Theme.fade(0xB0000000, strength) : argb);

        String text = (names.get() ? player.getName() + " " : "") + (distance.get() ? Math.round(blocks) + "m" : "");
        if (!text.isEmpty()) ui.shadowText(ui.small, text.trim(), x, y + 9 * scale + 9, argb);
    }

    private float[] points() {
        return shape.is("Triangle") ? TRIANGLE : shape.is("Chevron") ? CHEVRON : shape.is("Dot") ? DOT : ARROW;
    }

    private int colorOf(EntityPlayer player, float far) {
        if (colorBy.is("Team")) return Players.teamColor(player, color.get());
        if (colorBy.is("Fixed")) return color.get();
        return far < 0.5f ? Theme.mix(NEAR, MIDDLE, far * 2) : Theme.mix(MIDDLE, FAR, far * 2 - 1);
    }
}
