package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Players;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

public final class EnemyArrows extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", 40, 5, 100, 5));
    private final NumberSetting radius = add(new NumberSetting("Circle size", 45, 20, 120, 5));
    private final BooleanSetting distance = add(new BooleanSetting("Show distance", true));
    private final BooleanSetting teamColors = add(new BooleanSetting("Team colors", true));
    private final ColorSetting color = add(new ColorSetting("Color", 0xFF7A45));

    public EnemyArrows() {
        super("EnemyArrows", Category.RENDER, "Points to enemies outside your view.");
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        float centerX = event.resolution.getScaledWidth() / 2f, centerY = event.resolution.getScaledHeight() / 2f;
        double halfView = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(mc.gameSettings.fovSetting / 2)) * mc.displayWidth / mc.displayHeight));
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            float blocks = mc.thePlayer.getDistanceToEntity(player);
            if (blocks > range.get() || !Players.isEnemy(player)) continue;
            double yaw = Math.toDegrees(Math.atan2(player.posZ - mc.thePlayer.posZ, player.posX - mc.thePlayer.posX)) - 90;
            double angle = MathHelper.wrapAngleTo180_double(yaw - mc.thePlayer.rotationYaw);
            if (Math.abs(angle) < halfView) continue;
            int rgb = teamColors.get() ? Players.teamColor(player, color.get()) : color.get();
            float x = centerX + (float) (Math.sin(Math.toRadians(angle)) * radius.get());
            float y = centerY - (float) (Math.cos(Math.toRadians(angle)) * radius.get());
            drawArrow(x, y, (float) angle, rgb);
            if (!distance.get()) continue;
            String text = Math.round(blocks) + "m";
            mc.fontRendererObj.drawStringWithShadow(text, x - mc.fontRendererObj.getStringWidth(text) / 2f, y + 8, 0xFF000000 | rgb);
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void drawArrow(float x, float y, float angle, int rgb) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate(angle, 0, 0, 1);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 0.9f);
        GL11.glBegin(GL11.GL_TRIANGLES);
        GL11.glVertex2f(0, -6);
        GL11.glVertex2f(-5, 5);
        GL11.glVertex2f(0, 2.5f);
        GL11.glVertex2f(0, -6);
        GL11.glVertex2f(0, 2.5f);
        GL11.glVertex2f(5, 5);
        GL11.glEnd();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}
