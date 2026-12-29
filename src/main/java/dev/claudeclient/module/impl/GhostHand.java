package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.util.Crosshair;
import dev.claudeclient.util.Players;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSword;

/** The crosshair passes players, so clicks reach the block behind them. */
public final class GhostHand extends Module {
    private final BooleanSetting mine = add(new BooleanSetting("Mine blocks", true),
            "Mines blocks behind a teammate, and opens chests. Not while you hold a sword.");
    private final BooleanSetting place = add(new BooleanSetting("Place blocks", false),
            "Places the blocks in your hand behind a teammate.");
    private final BooleanSetting enemies = add(new BooleanSetting("Also enemies", false),
            "Reaches through enemies too, for example to get a bed they stand in front of. Never while you hold a weapon.");

    public GhostHand() {
        super("GhostHand", Category.PLAYER, "Mine and place blocks through your teammates.");
        Crosshair.ignore(entity -> isActive() && passes(entity));
    }

    private boolean passes(Entity entity) {
        // Shopkeepers can be in your team too, and have to stay clickable.
        if (!(entity instanceof EntityPlayer) || entity == mc.thePlayer || Players.isNpc((EntityPlayer) entity)) return false;
        if (!reachesBlocks()) return false;
        if (!mc.thePlayer.isOnSameTeam((EntityPlayer) entity)) return enemies.get() && !Players.holdsWeapon();
        // With an enemy behind the teammate, the click would hit them and not a block.
        return KbDisplace.targetAhead(true) == null;
    }

    private boolean reachesBlocks() {
        Item held = mc.thePlayer.getHeldItem() == null ? null : mc.thePlayer.getHeldItem().getItem();
        return held instanceof ItemBlock ? place.get() : mine.get() && !(held instanceof ItemSword);
    }
}
