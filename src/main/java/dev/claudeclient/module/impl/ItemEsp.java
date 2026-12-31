package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.Draw3D;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public final class ItemEsp extends Module {
    private final BooleanSetting iron = add(new BooleanSetting("Iron", true), "Shows dropped iron ingots.");
    private final BooleanSetting gold = add(new BooleanSetting("Gold", true), "Shows dropped gold ingots.");
    private final BooleanSetting diamond = add(new BooleanSetting("Diamonds", true), "Shows dropped diamonds.");
    private final BooleanSetting emerald = add(new BooleanSetting("Emeralds", true), "Shows dropped emeralds.");
    private final BooleanSetting amount = add(new BooleanSetting("Show amount", true), "Writes how many lie there, also when they are not one stack.");
    private final NumberSetting together = add(new NumberSetting("Count together (blocks)", 0.5, 0, 3, 0.1),
            "Items of the same kind this close to each other get one box and one number. 0 only counts single stacks.");

    public ItemEsp() {
        super("ItemESP", Category.RENDER, "Shows dropped iron, gold, diamonds and emeralds.");
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        List<Pile> piles = new ArrayList<>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityItem)) continue;
            ItemStack stack = ((EntityItem) entity).getEntityItem();
            int rgb = colorOf(stack.getItem());
            if (rgb == 0) continue;
            AxisAlignedBB box = Draw3D.box(entity, event.partialTicks).expand(0.08, 0.08, 0.08).offset(0, 0.22, 0);
            addTo(piles, entity, box, rgb, stack.stackSize);
        }
        Draw3D.begin();
        for (Pile pile : piles) {
            AxisAlignedBB box = pile.box;
            Draw3D.fill(box, 0x50000000 | pile.rgb);
            Draw3D.outline(box, 0xFF000000 | pile.rgb);
            if (amount.get() && pile.count > 1) {
                Draw3D.label(String.valueOf(pile.count), (box.minX + box.maxX) / 2, box.maxY + 0.2, (box.minZ + box.maxZ) / 2, 0xFF000000 | pile.rgb);
            }
        }
        Draw3D.end();
    }

    private void addTo(List<Pile> piles, Entity entity, AxisAlignedBB box, int rgb, int count) {
        double reach = together.get();
        if (reach > 0) {
            for (Pile pile : piles) {
                // Every kind of item has a color of its own.
                if (pile.rgb != rgb || pile.first.getDistanceSqToEntity(entity) > reach * reach) continue;
                pile.box = pile.box.union(box);
                pile.count += count;
                return;
            }
        }
        piles.add(new Pile(entity, box, rgb, count));
    }

    /** Items of one kind that lie together. */
    private static final class Pile {
        final Entity first;
        final int rgb;
        AxisAlignedBB box;
        int count;

        Pile(Entity first, AxisAlignedBB box, int rgb, int count) {
            this.first = first;
            this.box = box;
            this.rgb = rgb;
            this.count = count;
        }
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
