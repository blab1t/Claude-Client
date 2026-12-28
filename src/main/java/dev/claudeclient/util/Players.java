package dev.claudeclient.util;

import dev.claudeclient.module.impl.AntiBot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemSword;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;

public final class Players {
    private static final Minecraft mc = Minecraft.getMinecraft();

    private Players() {}

    /** NPCs are usually missing from the tab list. */
    public static boolean isNpc(EntityPlayer player) {
        return mc.getNetHandler() == null || mc.getNetHandler().getPlayerInfo(player.getUniqueID()) == null;
    }

    /** A real, living player entity. NPCs such as shopkeepers are absent from the tab list. */
    public static boolean isValidPlayer(EntityPlayer player) {
        return player != null && player != mc.thePlayer && !player.isDead && !(player.getHealth() <= 0) && !player.isSpectator()
                && mc.thePlayer != null && !AntiBot.shouldIgnore(player);
    }

    /** A real, living player who is not on our team. Use this for combat targeting. */
    public static boolean isEnemy(EntityPlayer player) {
        return isValidPlayer(player) && !mc.thePlayer.isOnSameTeam(player);
    }

    /** Something to fight: an enemy, or any living mob when those count too. Villagers are often shops. */
    public static boolean isTarget(Entity entity, boolean mobs) {
        if (entity instanceof EntityPlayer) return isEnemy((EntityPlayer) entity);
        return mobs && entity instanceof EntityLiving && !(entity instanceof EntityVillager) && entity.isEntityAlive();
    }

    /** Sticks count too, because servers hand them out with a lot of knockback. */
    public static boolean holdsWeapon() {
        if (mc.thePlayer.getHeldItem() == null) return false;
        Item item = mc.thePlayer.getHeldItem().getItem();
        return item instanceof ItemSword || item instanceof ItemAxe || item == Items.stick;
    }

    /** Health points, golden hearts included. Servers that hide them may send something that is not a number. */
    public static double health(EntityLivingBase enemy) {
        float health = enemy.getHealth() + enemy.getAbsorptionAmount();
        return Float.isNaN(health) ? 20 : health;
    }

    /** The share of every hit that armor and its Protection enchantments stop on average. */
    public static double protection(EntityLivingBase enemy) {
        int enchanted = 0;
        for (int slot = 1; slot < 5; slot++) {
            int level = EnchantmentHelper.getEnchantmentLevel(Enchantment.protection.effectId, enemy.getEquipmentInSlot(slot));
            if (level > 0) enchanted += (6 + level * level) / 4;
        }
        // Every hit uses a random part of the enchantments, between half and all of it.
        double magic = Math.min(20, Math.min(25, enchanted) * 0.75) / 25;
        return 1 - (1 - enemy.getTotalArmorValue() / 25.0) * (1 - magic);
    }

    public static boolean isEnemyWithin(double blocks) {
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (mc.thePlayer.getDistanceToEntity(player) <= blocks && isEnemy(player)) return true;
        }
        return false;
    }

    /** The color of the team prefix as RGB, or the fallback for players without one. */
    public static int teamColor(EntityPlayer player, int fallback) {
        Team team = player.getTeam();
        if (!(team instanceof ScorePlayerTeam)) return fallback;
        String codes = FontRenderer.getFormatFromString(((ScorePlayerTeam) team).getColorPrefix());
        for (int i = 1; i < codes.length(); i += 2) {
            if ("0123456789abcdef".indexOf(codes.charAt(i)) >= 0) return mc.fontRendererObj.getColorCode(codes.charAt(i)) & 0xFFFFFF;
        }
        return fallback;
    }
}
