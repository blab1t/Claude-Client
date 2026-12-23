package dev.claudeclient.module.impl;

import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.setting.Setting;
import dev.claudeclient.util.Ballistics;
import dev.claudeclient.util.Draw3D;
import net.minecraft.client.Minecraft;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;

import java.util.function.BiConsumer;

/** Draws a flight path by what it ends at, so one glance tells whether a pearl lands safely. */
final class LandingColors {
    private final ColorSetting top = new ColorSetting("Top of block", 0x4CC38A);
    private final ColorSetting side = new ColorSetting("Side of block", 0xFFC145);
    private final ColorSetting body = new ColorSetting("Player hit", 0xFF5C5C);
    private final ColorSetting nowhere = new ColorSetting("No landing", 0xFFFFFF);

    LandingColors(BiConsumer<Setting<?>, String> add) {
        add.accept(top, "When it lands on top of a block. A pearl is safe there.");
        add.accept(side, "When it hits the side or the bottom of a block, where you would fall.");
        add.accept(body, "When it hits a player or mob. The line gets thicker and the target lights up.");
        add.accept(nowhere, "When it ends in the void or too far away to tell.");
    }

    int of(Ballistics.Path path) {
        if (path.hitEntity != null) return body.get();
        if (path.side == null) return nowhere.get();
        return (path.side == EnumFacing.UP ? top : side).get();
    }

    static void draw(Ballistics.Path path, int rgb, float partialTicks) {
        Draw3D.line(path.points, path.hitEntity == null ? Draw3D.LINE_WIDTH : Draw3D.LINE_WIDTH * 2, 0xD0000000 | rgb);
        if (path.side != null) {
            // Flat on the side it hits.
            Vec3 at = path.end();
            EnumFacing.Axis axis = path.side.getAxis();
            AxisAlignedBB mark = new AxisAlignedBB(at.xCoord, at.yCoord, at.zCoord, at.xCoord, at.yCoord, at.zCoord)
                    .expand(axis == EnumFacing.Axis.X ? 0.02 : 0.3, axis == EnumFacing.Axis.Y ? 0.02 : 0.3, axis == EnumFacing.Axis.Z ? 0.02 : 0.3);
            Draw3D.fill(mark, 0x48000000 | rgb);
            Draw3D.outline(mark, 0xFF000000 | rgb);
        } else if (path.hitEntity != null && path.hitEntity != Minecraft.getMinecraft().thePlayer) {
            // The own hitbox would only be in the way.
            AxisAlignedBB box = Draw3D.box(path.hitEntity, partialTicks).expand(0.05, 0.05, 0.05);
            Draw3D.fill(box, 0x50000000 | rgb);
            Draw3D.outline(box, 0xFF000000 | rgb);
        }
    }
}
