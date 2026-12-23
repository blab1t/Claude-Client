package dev.claudeclient.module.impl;

import dev.claudeclient.module.Category;
import dev.claudeclient.module.Module;
import dev.claudeclient.setting.BooleanSetting;
import dev.claudeclient.setting.ColorSetting;
import dev.claudeclient.util.Ballistics;
import dev.claudeclient.util.Draw3D;
import dev.claudeclient.util.Players;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFireball;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class Trajectories extends Module {
    private final BooleanSetting fireballs = add(new BooleanSetting("Fireballs", true));
    private final BooleanSetting others = add(new BooleanSetting("Other players' aim", false));
    private final ColorSetting color = add(new ColorSetting("Color", 0xFFFFFF));
    private final ColorSetting hitColor = add(new ColorSetting("Color when it hits", 0x4CC38A));

    public Trajectories() {
        super("Trajectories", Category.RENDER, "Shows where your bow, pearl or fireball will go.");
    }

    @SubscribeEvent
    public void onRender(RenderWorldLastEvent event) {
        Draw3D.begin();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player != mc.thePlayer && (!others.get() || !Players.isEnemy(player))) continue;
            if (player.getHeldItem() != null && player.getHeldItem().getItem() instanceof ItemFireball && !fireballs.get()) continue;
            Ballistics.Shot shot = Ballistics.held(player, event.partialTicks);
            if (shot != null) draw(Ballistics.trace(mc.theWorld, shot, player, 0), event.partialTicks);
        }
        Draw3D.end();
    }

    private void draw(Ballistics.Path path, float partialTicks) {
        int rgb = (path.hitEntity != null ? hitColor : color).get();
        Draw3D.line(path.points, 0xD0000000 | rgb);
        if (path.hitEntity != null) Draw3D.outline(Draw3D.box(path.hitEntity, partialTicks), 0xFF000000 | rgb);
        else if (path.lands) marker(path.end(), rgb);
    }

    static void marker(Vec3 at, int rgb) {
        AxisAlignedBB box = new AxisAlignedBB(at.xCoord, at.yCoord, at.zCoord, at.xCoord, at.yCoord, at.zCoord).expand(0.2, 0.2, 0.2);
        Draw3D.fill(box, 0x60000000 | rgb);
        Draw3D.outline(box, 0xFF000000 | rgb);
    }
}
