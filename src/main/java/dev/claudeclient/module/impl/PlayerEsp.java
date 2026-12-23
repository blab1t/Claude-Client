package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.util.Draw3D;
import dev.claudeclient.util.Players;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public final class PlayerEsp extends Module {
    private final BooleanSetting visible = add(new BooleanSetting("Visible players", true),
            "Shows players who are not invisible.");
    private final BooleanSetting invisible = add(new BooleanSetting("Invisible players", true),
            "Shows players with an invisibility potion.");
    private final BooleanSetting labels = add(new BooleanSetting("Name tags", true),
            "Name, health and distance above each player.");
    private final BooleanSetting equipment = add(new BooleanSetting("Armor and held item", true),
            "Icons of what each player wears and holds.");
    private final BooleanSetting teamColors = add(new BooleanSetting("Team colors", true),
            "Uses the color of the team instead of the one below.");
    private final ColorSetting color = add(new ColorSetting("Color", 0x4D8DFF),
            "For players without a team color.");
    private final ColorSetting invisibleColor = add(new ColorSetting("Invisible color", 0xFF6BC1),
            "For invisible players, whatever their team is.");

    /** Collected while drawing the world, drawn with the overlay right after. */
    private final List<Gear> gear = new ArrayList<>();

    public PlayerEsp() {
        super("ESP", Category.RENDER, "Shows players through walls, invisible ones too.");
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        gear.clear();
        Draw3D.begin();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (!Players.isValidPlayer(player) || !(player.isInvisible() ? invisible : visible).get()) continue;

            int rgb = player.isInvisible() ? invisibleColor.get() : teamColors.get() ? Players.teamColor(player, color.get()) : color.get();
            AxisAlignedBB box = Draw3D.box(player, event.partialTicks).expand(0.05, 0.05, 0.05);
            Draw3D.fill(box, 0x30000000 | rgb);
            Draw3D.outline(box, 0xFF000000 | rgb);
            if (equipment.get()) {
                float[] screen = Draw3D.project((box.minX + box.maxX) / 2, box.maxY + (labels.get() ? 1.1 : 0.7), (box.minZ + box.maxZ) / 2);
                List<ItemStack> items = itemsOf(player);
                if (screen != null && !items.isEmpty()) gear.add(new Gear(screen, items));
            }
            if (!labels.get()) continue;
            String text = player.getName() + "  " + Math.round(player.getHealth()) + " HP  " + Math.round(mc.thePlayer.getDistanceToEntity(player)) + "m";
            // Above the vanilla name tag.
            Draw3D.label(text, (box.minX + box.maxX) / 2, box.maxY + 0.7, (box.minZ + box.maxZ) / 2, 0xFF000000 | rgb);
        }
        Draw3D.end();
    }

    /** Icons are drawn with the overlay, where item rendering works normally. */
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        for (Gear entry : gear) {
            float x = entry.x - entry.items.size() * 6;
            for (ItemStack stack : entry.items) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(x, entry.y - 12, 0);
                GlStateManager.scale(0.75f, 0.75f, 1f);
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
                GlStateManager.popMatrix();
                x += 12;
            }
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
    }

    @Override
    protected void onDisable() {
        gear.clear();
    }

    /** Held item first, then helmet to boots. */
    private static List<ItemStack> itemsOf(EntityPlayer player) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : new int[]{0, 4, 3, 2, 1}) {
            if (player.getEquipmentInSlot(slot) != null) items.add(player.getEquipmentInSlot(slot));
        }
        return items;
    }

    private static final class Gear {
        final float x, y;
        final List<ItemStack> items;

        Gear(float[] screen, List<ItemStack> items) {
            this.x = screen[0];
            this.y = screen[1];
            this.items = items;
        }
    }
}
