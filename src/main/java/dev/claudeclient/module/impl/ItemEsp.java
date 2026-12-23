package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.util.Draw3D;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ItemEsp extends Module {
    private final BooleanSetting iron = add(new BooleanSetting("Iron", true), "Shows dropped iron ingots.");
    private final BooleanSetting gold = add(new BooleanSetting("Gold", true), "Shows dropped gold ingots.");
    private final BooleanSetting diamond = add(new BooleanSetting("Diamonds", true), "Shows dropped diamonds.");
    private final BooleanSetting emerald = add(new BooleanSetting("Emeralds", true), "Shows dropped emeralds.");
    private final BooleanSetting amount = add(new BooleanSetting("Show amount", true), "Writes how many lie there.");

    public ItemEsp() {
        super("ItemESP", Category.RENDER, "Shows dropped iron, gold, diamonds and emeralds.");
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw3D.begin();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityItem)) continue;
            ItemStack stack = ((EntityItem) entity).getEntityItem();
            int rgb = colorOf(stack.getItem());
            if (rgb == 0) continue;
            AxisAlignedBB box = Draw3D.box(entity, event.partialTicks).expand(0.08, 0.08, 0.08).offset(0, 0.22, 0);
            Draw3D.fill(box, 0x50000000 | rgb);
            Draw3D.outline(box, 0xFF000000 | rgb);
            if (amount.get() && stack.stackSize > 1) {
                Draw3D.label(String.valueOf(stack.stackSize), (box.minX + box.maxX) / 2, box.maxY + 0.2, (box.minZ + box.maxZ) / 2, 0xFF000000 | rgb);
            }
        }
        Draw3D.end();
    }

    /** 0 when the item should not be shown. */
    private int colorOf(Item item) {
        if (item == Items.iron_ingot && iron.get()) return 0xE4E7EB;
        if (item == Items.gold_ingot && gold.get()) return 0xFFC145;
        if (item == Items.diamond && diamond.get()) return 0x3FD0E0;
        if (item == Items.emerald && emerald.get()) return 0x4CC38A;
        return 0;
    }
}
