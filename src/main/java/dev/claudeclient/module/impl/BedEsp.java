package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.NumberSetting;
import dev.claudeclient.util.BedScanner;
import dev.claudeclient.util.Draw3D;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BedEsp extends Module {
    private static final int DEFENSE_LAYERS = 4;
    private static final double BED_HEIGHT = 0.5625;

    private final NumberSetting range = add(new NumberSetting("Range (chunks)", 5, 1, 10, 1),
            "How far around you beds are searched. A chunk is 16 blocks.");
    private final ColorSetting color = add(new ColorSetting("Color", 0xFF5C5C),
            "Color of the box around a bed.");
    private final BooleanSetting openSides = add(new BooleanSetting("Highlight open sides", true),
            "Marks sides with only air, water, fire and the like in front of them.");
    private final ColorSetting openColor = add(new ColorSetting("Open side color", 0xFFC145),
            "Color of the open sides and of the defense text.");
    private final BooleanSetting defense = add(new BooleanSetting("List defense blocks", true),
            "Names the blocks around the bed, the innermost layer first.");
    private final BooleanSetting obsidian = add(new BooleanSetting("Highlight obsidian", true),
            "Marks every block of obsidian that protects the bed, also behind other blocks.");
    private final ColorSetting obsidianColor = add(new ColorSetting("Obsidian color", 0xA66BFF),
            "Color of the obsidian.");

    private final BedScanner scanner = new BedScanner();
    /** Defense text per bed, refreshed twice a second. */
    private final Map<BlockPos, String> defenses = new HashMap<>();
    /** Obsidian around any of the beds, refreshed together with the texts. */
    private final Set<BlockPos> obsidianBlocks = new HashSet<>();
    private int ticks;

    public BedEsp() {
        super("BedESP", Category.RENDER, "Boxes beds, their open sides and what protects them.");
    }

    @Override
    protected void onDisable() {
        scanner.clear();
        defenses.clear();
        obsidianBlocks.clear();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || mc.thePlayer == null) return;
        scanner.update(range.get().intValue());
        if (ticks++ % 10 != 0) return;
        defenses.clear();
        obsidianBlocks.clear();
        if (!defense.get() && !obsidian.get()) return;
        for (BlockPos head : scanner.beds()) defenses.put(head, describeDefense(head));
    }

    /** Follows the solid blocks outwards from the bed and names them, innermost layer first. Remembers the obsidian. */
    private String describeDefense(BlockPos head) {
        BlockPos foot = BedScanner.footOf(head);
        Set<BlockPos> seen = new HashSet<>(Arrays.asList(head, foot));
        List<BlockPos> layer = Arrays.asList(head, foot);
        Set<String> names = new LinkedHashSet<>();
        for (int depth = 0; depth < DEFENSE_LAYERS && !layer.isEmpty(); depth++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : layer) {
                for (EnumFacing side : EnumFacing.VALUES) {
                    BlockPos neighbor = pos.offset(side);
                    // Anything below the bed is the island itself.
                    if (neighbor.getY() < head.getY() || !seen.add(neighbor) || isOpen(neighbor)) continue;
                    Block block = mc.theWorld.getBlockState(neighbor).getBlock();
                    names.add(block.getLocalizedName());
                    if (block == Blocks.obsidian) obsidianBlocks.add(neighbor);
                    next.add(neighbor);
                }
            }
            layer = next;
        }
        return names.isEmpty() ? "No defense" : String.join(", ", names);
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw3D.begin();
        if (obsidian.get()) {
            for (BlockPos pos : obsidianBlocks) {
                AxisAlignedBB block = new AxisAlignedBB(pos, pos.add(1, 1, 1));
                Draw3D.fill(block, obsidianColor.argb(0x38));
                Draw3D.outline(block, obsidianColor.argb(0xFF));
            }
        }
        for (BlockPos head : scanner.beds()) {
            BlockPos foot = BedScanner.footOf(head);
            draw(head, foot, mc.theWorld.getBlockState(head).getValue(BlockBed.FACING).getOpposite());
            String text = defenses.get(head);
            if (defense.get() && text != null) {
                Draw3D.label(text, (head.getX() + foot.getX() + 1) / 2.0, head.getY() + 1.4, (head.getZ() + foot.getZ() + 1) / 2.0, openColor.argb(0xFF));
            }
        }
        Draw3D.end();
    }

    private void draw(BlockPos head, BlockPos foot, EnumFacing toFoot) {
        AxisAlignedBB box = half(head).union(half(foot));
        Draw3D.fill(box, color.argb(0x38));
        if (openSides.get()) {
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side == EnumFacing.DOWN) continue;
                if (side != toFoot && isOpen(head.offset(side))) Draw3D.face(half(head), side, openColor.argb(0xA0));
                if (side != toFoot.getOpposite() && isOpen(foot.offset(side))) Draw3D.face(half(foot), side, openColor.argb(0xA0));
            }
        }
        Draw3D.outline(box, color.argb(0xFF));
    }

    private static AxisAlignedBB half(BlockPos pos) {
        return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + BED_HEIGHT, pos.getZ() + 1);
    }

    /** Air, water, lava, fire, plants and the like. */
    private boolean isOpen(BlockPos pos) {
        return !mc.theWorld.getBlockState(pos).getBlock().getMaterial().isSolid();
    }
}
