package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.setting.BooleanSetting;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemSnowball;

public final class FastPlace extends Clicker {
    private final BooleanSetting throwables = add(new BooleanSetting("Throw faster too", false),
            "Also clicks for snowballs, eggs and bottles o' enchanting.");

    public FastPlace() {
        super("FastPlace", Category.PLAYER, "Hold use to place blocks like a fast clicker would.", 11, 30);
    }

    @Override
    protected KeyBinding button() {
        return mc.gameSettings.keyBindUseItem;
    }

    @Override
    protected boolean takesOver() {
        if (mc.thePlayer.getHeldItem() == null) return false;
        Item item = mc.thePlayer.getHeldItem().getItem();
        return item instanceof ItemBlock || throwables.get() && (item instanceof ItemSnowball || item instanceof ItemEgg || item instanceof ItemExpBottle);
    }
}
